package com.example.earthquakes.ui.list

import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.example.earthquakes.domain.model.Earthquake
import com.example.earthquakes.util.DateUtils

class EarthquakeAdapter(
    private val onItemClick: (Earthquake) -> Unit
) : RecyclerView.Adapter<EarthquakeAdapter.EarthquakeViewHolder>() {

    private val earthquakes = mutableListOf<Earthquake>()

    fun submitList(newList: List<Earthquake>) {
        val diffResult = DiffUtil.calculateDiff(object : DiffUtil.ItemCallback<Earthquake>() {
            override fun areItemsTheSame(oldItem: Earthquake, newItem: Earthquake): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Earthquake, newItem: Earthquake): Boolean {
                return oldItem == newItem
            }
        }.let { callback ->
            object : DiffUtil.Callback() {
                override fun getOldListSize() = earthquakes.size
                override fun getNewListSize() = newList.size
                override fun areItemsTheSame(oldPos: Int, newPos: Int) =
                    callback.areItemsTheSame(earthquakes[oldPos], newList[newPos])
                override fun areContentsTheSame(oldPos: Int, newPos: Int) =
                    callback.areContentsTheSame(earthquakes[oldPos], newList[newPos])
            }
        })
        earthquakes.clear()
        earthquakes.addAll(newList)
        diffResult.dispatchUpdatesTo(this)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EarthquakeViewHolder {
        return EarthquakeViewHolder(createItemView(parent))
    }

    override fun onBindViewHolder(holder: EarthquakeViewHolder, position: Int) {
        holder.bind(earthquakes[position])
    }

    override fun getItemCount() = earthquakes.size

    private fun createItemView(parent: ViewGroup): View {
        val context = parent.context
        val isHighMag = false // Will be determined in bind

        val rootLayout = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, 16, 16, 16)
        }

        // Red left bar (4dp wide, initially transparent)
        val leftBar = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(4.dpToPx(context), ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            tag = "leftBar"
        }
        rootLayout.addView(leftBar)

        // Text area
        val textLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                weight = 1f
            }
            setPadding(16, 0, 0, 0)
        }

        // Magnitude text
        val magnitudeText = TextView(context).apply {
            textSize = 18f
            tag = "magnitude"
        }
        textLayout.addView(magnitudeText)

        // Place text
        val placeText = TextView(context).apply {
            textSize = 14f
            tag = "place"
        }
        textLayout.addView(placeText)

        // Time text
        val timeText = TextView(context).apply {
            textSize = 12f
            tag = "time"
        }
        textLayout.addView(timeText)

        rootLayout.addView(textLayout)

        return rootLayout
    }

    private fun Int.dpToPx(context: android.content.Context): Int {
        return (this * context.resources.displayMetrics.density).toInt()
    }

    inner class EarthquakeViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(earthquake: Earthquake) {
            val isHighMag = earthquake.magnitude >= 7.5

            // Left bar
            val leftBar = itemView.findViewWithTag<View>("leftBar")
            if (isHighMag) {
                leftBar.setBackgroundColor(0xFFD32F2F.toInt()) // Red
            } else {
                leftBar.setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }

            // Root background
            if (isHighMag) {
                itemView.setBackgroundColor(0xFFFFEBEE.toInt()) // Light red
            } else {
                itemView.setBackgroundColor(android.graphics.Color.WHITE)
            }

            // Magnitude
            val magnitudeText = itemView.findViewWithTag<TextView>("magnitude")
            magnitudeText.text = String.format("%.1f", earthquake.magnitude)
            if (isHighMag) {
                magnitudeText.setTextColor(0xFFD32F2F.toInt())
                magnitudeText.setTypeface(null, Typeface.BOLD)
            } else {
                magnitudeText.setTextColor(0xFF333333.toInt())
                magnitudeText.setTypeface(null, Typeface.NORMAL)
            }

            // Place
            val placeText = itemView.findViewWithTag<TextView>("place")
            placeText.text = earthquake.place

            // Time
            val timeText = itemView.findViewWithTag<TextView>("time")
            timeText.text = DateUtils.formatEpochMillis(earthquake.time)

            // Click
            itemView.setOnClickListener { onItemClick(earthquake) }
        }
    }
}