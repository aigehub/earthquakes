package com.example.earthquakes.ui.list

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.earthquakes.data.api.RetrofitFactory
import com.example.earthquakes.data.repository.EarthquakeRepository
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.launch

/**
 * Fragment displaying the list of earthquakes.
 * All UI created programmatically — no XML layouts.
 *
 * Layout structure:
 *   LinearLayout (vertical)
 *   ├── HorizontalScrollView (filter bar)
 *   │     └── LinearLayout (vertical, contains 4 ChipGroups)
 *   └── RecyclerView (weight=1)
 */
class EarthquakeListFragment : Fragment() {

    private lateinit var viewModel: EarthquakeListViewModel
    private lateinit var adapter: EarthquakeAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView

    // Chip groups kept as fields so we can update their selection state if needed.
    private lateinit var magnitudeGroup: ChipGroup
    private lateinit var regionGroup: ChipGroup
    private lateinit var timeGroup: ChipGroup
    private lateinit var tsunamiGroup: ChipGroup

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        android.util.Log.d("EarthquakeList", "onViewCreated")
        val repository = EarthquakeRepository(RetrofitFactory.createApiService())
        viewModel = ViewModelProvider(
            this,
            EarthquakeListViewModelFactory(repository)
        )[EarthquakeListViewModel::class.java]
        android.util.Log.d("EarthquakeList", "viewModel created")

        setupViews(view)
        observeState()
    }

    private fun setupViews(root: View) {
        val context = requireContext()
        val density = resources.displayMetrics.density
        val rootLayout = root as LinearLayout

        // ─── Filter bar (HorizontalScrollView wrapping a vertical column of ChipGroups) ───
        val filterBar = HorizontalScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
            isHorizontalScrollBarEnabled = false
            // Vertical scroll inside the filter column itself
            isVerticalScrollBarEnabled = false
        }

        val filterColumn = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                (8 * density).toInt(),
                (8 * density).toInt(),
                (8 * density).toInt(),
                (4 * density).toInt(),
            )
        }

        val (magRow, magGroup) = buildSingleSelectGroup(
            context = context,
            label = "震级",
            options = MagnitudeRange.entries.map { it.label to it },
            initialCheckedIndex = 0,
            onSelected = { viewModel.setFilter(viewModel.filter.value.copy(magnitude = it)) },
        )
        magnitudeGroup = magGroup
        val (regionRow, regGroup) = buildSingleSelectGroup(
            context = context,
            label = "区域",
            options = Region.entries.map { it.label to it },
            initialCheckedIndex = 0,
            onSelected = { viewModel.setFilter(viewModel.filter.value.copy(region = it)) },
        )
        regionGroup = regGroup
        val (timeRow, timeGrp) = buildSingleSelectGroup(
            context = context,
            label = "时间",
            options = TimeWindow.entries.map { it.label to it },
            initialCheckedIndex = 0,
            onSelected = { viewModel.setFilter(viewModel.filter.value.copy(timeWindow = it)) },
        )
        timeGroup = timeGrp
        val (tsuRow, tsuGrp) = buildSingleSelectGroup(
            context = context,
            label = "海啸",
            options = listOf("全部" to false, "仅海啸" to true),
            initialCheckedIndex = 0,
            onSelected = { viewModel.setFilter(viewModel.filter.value.copy(tsunamiOnly = it)) },
        )
        tsunamiGroup = tsuGrp

        filterColumn.addView(magRow)
        filterColumn.addView(regionRow)
        filterColumn.addView(timeRow)
        filterColumn.addView(tsuRow)

        filterBar.addView(filterColumn)

        // ─── List area wrapped in a FrameLayout so we can overlay ProgressBar + empty/error text ───
        val listContainer = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
        }

        recyclerView = RecyclerView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
            layoutManager = LinearLayoutManager(context)
        }

        progressBar = ProgressBar(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ).apply { gravity = Gravity.CENTER }
            visibility = View.GONE
        }

        errorText = TextView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
            ).apply { gravity = Gravity.CENTER }
            textSize = 16f
            setTextColor(ContextCompat.getColor(context, android.R.color.holo_red_dark))
            visibility = View.GONE
        }

        adapter = EarthquakeAdapter { earthquake ->
            val action = EarthquakeListFragmentDirections
                .actionListToDetail(earthquake.id)
            findNavController().navigate(action)
        }
        recyclerView.adapter = adapter

        listContainer.addView(recyclerView)
        listContainer.addView(progressBar)
        listContainer.addView(errorText)

        rootLayout.addView(filterBar)
        rootLayout.addView(listContainer)
    }

    /**
     * Build a labeled, single-selection ChipGroup row wrapped in a horizontal LinearLayout.
     * Returns a Pair: (outer row view to add to the column, ChipGroup to attach listeners to).
     */
    private fun <T : Any> buildSingleSelectGroup(
        context: android.content.Context,
        label: String,
        options: List<Pair<String, T>>,
        initialCheckedIndex: Int,
        onSelected: (T) -> Unit,
    ): Pair<LinearLayout, ChipGroup> {
        val density = resources.displayMetrics.density
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, (4 * density).toInt(), 0, (4 * density).toInt())
        }

        val labelView = TextView(context).apply {
            text = label
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, android.R.color.darker_gray))
            layoutParams = LinearLayout.LayoutParams(
                (60 * density).toInt(),
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }
        row.addView(labelView)

        val group = ChipGroup(context).apply {
            isSingleSelection = true
            isSelectionRequired = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            )
        }

        options.forEachIndexed { index, (chipLabel, value) ->
            val chip = Chip(context).apply {
                text = chipLabel
                isCheckable = true
                isChecked = index == initialCheckedIndex
                tag = value
                setEnsureMinTouchTargetSize(false)
            }
            group.addView(chip)
        }

        group.setOnCheckedStateChangeListener { cg, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = cg.findViewById<Chip>(checkedId)
            @Suppress("UNCHECKED_CAST")
            val value = chip.tag as? T ?: return@setOnCheckedStateChangeListener
            onSelected(value)
        }

        row.addView(group)
        return row to group
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    when (state) {
                        is EarthquakeListUiState.Loading -> {
                            progressBar.visibility = View.VISIBLE
                            recyclerView.visibility = View.GONE
                            errorText.visibility = View.GONE
                        }
                        is EarthquakeListUiState.Success -> {
                            progressBar.visibility = View.GONE
                            if (state.earthquakes.isEmpty()) {
                                recyclerView.visibility = View.GONE
                                errorText.visibility = View.VISIBLE
                                errorText.setTextColor(
                                    ContextCompat.getColor(requireContext(), android.R.color.darker_gray),
                                )
                                errorText.text = "无符合条件的地震"
                            } else {
                                adapter.submitList(state.earthquakes)
                                recyclerView.visibility = View.VISIBLE
                                errorText.visibility = View.GONE
                            }
                        }
                        is EarthquakeListUiState.Error -> {
                            progressBar.visibility = View.GONE
                            recyclerView.visibility = View.GONE
                            errorText.visibility = View.VISIBLE
                            errorText.setTextColor(
                                ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark),
                            )
                            errorText.text = state.message
                        }
                    }
                }
            }
        }
    }
}
