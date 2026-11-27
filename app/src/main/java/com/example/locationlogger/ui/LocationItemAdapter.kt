package com.example.locationlogger.ui

import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.recyclerview.widget.RecyclerView
import com.example.locationlogger.model.LocationEntry
import com.example.locationlogger.databinding.LocationItemBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class LocationItemAdapter (
    private val onClick: (LocationEntry) -> Unit
) : RecyclerView.Adapter<LocationItemAdapter.VH>() {

    private var items: List<LocationEntry> = emptyList()

    fun submit(list: List<LocationEntry>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LocationItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.b.tvTime.text = formatTime(item.timestamp)
        holder.b.tvCoords.text = "%.5f, %.5f".format(item.latitude, item.longitude)
        holder.b.tvAddress.text = item.address.ifEmpty { "Address unavailable" }
        holder.b.root.setOnClickListener { onClick(item) }
    }

    class VH(val b: LocationItemBinding) : RecyclerView.ViewHolder(b.root)

    companion object {
        @RequiresApi(Build.VERSION_CODES.O)
        private val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")
            .withZone(ZoneId.systemDefault())

        @RequiresApi(Build.VERSION_CODES.O)
        fun formatTime(epochMillis: Long): String = formatter.format(Instant.ofEpochMilli(epochMillis))
    }
}
