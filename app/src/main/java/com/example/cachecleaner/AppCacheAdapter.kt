package com.example.cachecleaner

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.cachecleaner.databinding.ItemAppCacheBinding

class AppCacheAdapter(
    private val apps: MutableList<AppCacheInfo>,
    private val onSelectedChanged: (AppCacheInfo, Boolean) -> Unit,
    private val onClearClick: (AppCacheInfo) -> Unit
) : RecyclerView.Adapter<AppCacheAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemAppCacheBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAppCacheBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val app = apps[position]

        holder.binding.appIcon.setImageDrawable(app.icon)
        holder.binding.appLabel.text = app.label
        holder.binding.appCacheSize.text = CacheScanner.formatBytes(app.cacheBytes)

        holder.binding.checkSelected.setOnCheckedChangeListener(null)
        holder.binding.checkSelected.isChecked = app.selected
        holder.binding.checkSelected.setOnCheckedChangeListener { _, isChecked ->
            app.selected = isChecked
            onSelectedChanged(app, isChecked)
        }

        holder.binding.btnClear.setOnClickListener { onClearClick(app) }
    }

    override fun getItemCount(): Int = apps.size

    fun getApps(): List<AppCacheInfo> = apps

    fun updateCacheSize(packageName: String, newBytes: Long?) {
        val index = apps.indexOfFirst { it.packageName == packageName }
        if (index != -1) {
            apps[index] = apps[index].copy(cacheBytes = newBytes)
            notifyItemChanged(index)
        }
    }
}
