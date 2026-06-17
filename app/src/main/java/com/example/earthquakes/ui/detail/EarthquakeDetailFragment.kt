package com.example.earthquakes.ui.detail

import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.earthquakes.data.api.RetrofitFactory
import com.example.earthquakes.data.repository.EarthquakeRepository
import com.example.earthquakes.map.IMapProvider
import com.example.earthquakes.map.MapPreference
import com.example.earthquakes.map.MapProviderFactory
import com.example.earthquakes.map.MapType
import com.example.earthquakes.util.DateUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.launch

/**
 * Fragment showing earthquake detail info and map.
 * Supports switching between map providers via BottomSheet.
 * All UI created programmatically.
 */
class EarthquakeDetailFragment : Fragment() {

    private val args: EarthquakeDetailFragmentArgs by navArgs()
    private lateinit var viewModel: EarthquakeDetailViewModel
    private lateinit var mapContainer: FrameLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var detailContainer: LinearLayout
    private var currentMapProvider: IMapProvider? = null

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return FrameLayout(requireContext()).apply {
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val repository = EarthquakeRepository(RetrofitFactory.createApiService())
        viewModel = ViewModelProvider(
            this,
            EarthquakeDetailViewModelFactory(requireActivity().application, repository, args.earthquakeId)
        )[EarthquakeDetailViewModel::class.java]

        android.util.Log.d("EarthquakeDetail", "onViewCreated")
        setupViews(view)
        observeState()
    }

    private fun setupViews(root: View) {
        val context = requireContext()
        val density = resources.displayMetrics.density

        val rootLayout = root as FrameLayout

        // Main container: vertical ScrollView
        val scrollView = ScrollView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val mainContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Map container (top 40% of screen height)
        val screenHeight = resources.displayMetrics.heightPixels
        mapContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (screenHeight * 0.4).toInt()
            )
        }

        // Switch map button (overlaid on map)
        val switchMapButton = Button(context).apply {
            text = "🗺️ 切换地图"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#80000000"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = (8 * density).toInt()
                marginEnd = (8 * density).toInt()
            }
            setOnClickListener { showMapPicker() }
        }

        mapContainer.addView(switchMapButton)

        // Detail info container
        detailContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(
                (16 * density).toInt(),
                (16 * density).toInt(),
                (16 * density).toInt(),
                (16 * density).toInt()
            )
        }

        // Progress bar
        progressBar = ProgressBar(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
            visibility = View.GONE
        }

        mainContainer.addView(mapContainer)
        mainContainer.addView(detailContainer)
        scrollView.addView(mainContainer)
        rootLayout.addView(scrollView)
        rootLayout.addView(progressBar)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when {
                        state.isLoading -> {
                            progressBar.visibility = View.VISIBLE
                            detailContainer.visibility = View.GONE
                        }
                        state.error != null -> {
                            progressBar.visibility = View.GONE
                            detailContainer.visibility = View.VISIBLE
                            detailContainer.removeAllViews()
                            val errorTv = TextView(requireContext()).apply {
                                text = state.error
                                setTextColor(Color.RED)
                            }
                            detailContainer.addView(errorTv)
                        }
                        state.earthquake != null -> {
                            progressBar.visibility = View.GONE
                            detailContainer.visibility = View.VISIBLE
                            showDetail(state.earthquake)
                            showMap(state.earthquake)
                        }
                    }
                }
            }
        }
    }

    private fun showDetail(earthquake: com.example.earthquakes.domain.model.Earthquake) {
        val context = requireContext()
        val density = resources.displayMetrics.density
        detailContainer.removeAllViews()

        val fields = listOf(
            "震级" to "${earthquake.magnitude}",
            "地点" to earthquake.place,
            "时间" to DateUtils.formatEpochMillis(earthquake.time),
            "深度" to "${earthquake.depth} km",
            "海啸" to if (earthquake.tsunami) "是" else "否",
            "警报等级" to (earthquake.alertLevel ?: "无")
        )

        fields.forEach { (label, value) ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
            }

            val labelTv = TextView(context).apply {
                text = label
                setTypeface(typeface, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.3f)
            }

            val valueTv = TextView(context).apply {
                text = value
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            }

            row.addView(labelTv)
            row.addView(valueTv)
            detailContainer.addView(row)
        }
    }

    private fun showMap(earthquake: com.example.earthquakes.domain.model.Earthquake) {
        currentMapProvider?.onDestroy()
        mapContainer.removeAllViews()

        // Re-add switch button after clearing
        val density = resources.displayMetrics.density
        val switchMapButton = Button(requireContext()).apply {
            text = "🗺️ 切换地图"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#80000000"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                topMargin = (8 * density).toInt()
                marginEnd = (8 * density).toInt()
            }
            setOnClickListener { showMapPicker() }
        }
        mapContainer.addView(switchMapButton)

        val selectedType = MapPreference.getSelectedMapType(requireContext())
        val provider = MapProviderFactory.create(selectedType)
        currentMapProvider = provider

        provider.initialize(mapContainer, viewLifecycleOwner)
        provider.addMarker(earthquake.latitude, earthquake.longitude, "M ${earthquake.magnitude}")
        provider.moveCamera(earthquake.latitude, earthquake.longitude, 8f)
    }

    private fun showMapPicker() {
        val availableTypes = MapProviderFactory.availableProviders()
        val currentType = MapPreference.getSelectedMapType(requireContext())

        val dialog = BottomSheetDialog(requireContext())
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 32)
        }

        val title = TextView(requireContext()).apply {
            text = "选择地图平台"
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        container.addView(title)

        availableTypes.forEach { mapType ->
            val item = TextView(requireContext()).apply {
                text = if (mapType == currentType) "✅ ${mapType.label}" else "   ${mapType.label}"
                textSize = 16f
                setPadding(0, 24, 0, 24)
                setOnClickListener {
                    MapPreference.saveSelectedMapType(requireContext(), mapType)
                    dialog.dismiss()
                    // Reload map with new provider
                    val state = viewModel.uiState.value
                    if (state.earthquake != null) {
                        showMap(state.earthquake)
                    }
                }
            }
            container.addView(item)
        }

        dialog.setContentView(container)
        dialog.show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        currentMapProvider?.onDestroy()
        currentMapProvider = null
    }
}