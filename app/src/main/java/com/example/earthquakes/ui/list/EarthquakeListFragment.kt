package com.example.earthquakes.ui.list

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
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
import kotlinx.coroutines.launch

/**
 * Fragment displaying the list of earthquakes.
 * All UI created programmatically — no XML layouts.
 */
class EarthquakeListFragment : Fragment() {

    private lateinit var viewModel: EarthquakeListViewModel
    private lateinit var adapter: EarthquakeAdapter
    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorText: TextView

    override fun onCreateView(
        inflater: android.view.LayoutInflater,
        container: android.view.ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Programmatic root container — child views are added in setupViews().
        return FrameLayout(requireContext()).apply {
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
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

        // Root is a FrameLayout (the view passed in)
        val container = root as FrameLayout

        // RecyclerView
        recyclerView = RecyclerView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            layoutManager = LinearLayoutManager(context)
        }

        // ProgressBar (centered)
        progressBar = ProgressBar(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            ).apply { gravity = Gravity.CENTER }
            visibility = View.GONE
        }

        // Error text (centered)
        errorText = TextView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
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

        container.addView(recyclerView)
        container.addView(progressBar)
        container.addView(errorText)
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
                            recyclerView.visibility = View.VISIBLE
                            errorText.visibility = View.GONE
                            adapter.submitList(state.earthquakes)
                        }
                        is EarthquakeListUiState.Error -> {
                            progressBar.visibility = View.GONE
                            recyclerView.visibility = View.GONE
                            errorText.visibility = View.VISIBLE
                            errorText.text = state.message
                        }
                    }
                }
            }
        }
    }
}