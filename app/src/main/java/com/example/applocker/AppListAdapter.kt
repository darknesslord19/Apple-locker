package com.example.applocker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.applocker.databinding.ItemAppBinding

class AppListAdapter(
    private val apps: MutableList<AppInfo>,
    private val onToggle: (AppInfo, Boolean) -> Unit,
    private val onRedirectClick: (AppInfo) -> Unit,
    private val onOpenRealClick: (AppInfo) -> Unit,
    private val onClearCacheClick: (AppInfo) -> Unit
) : RecyclerView.Adapter<AppListAdapter.AppViewHolder>() {

    inner class AppViewHolder(val binding: ItemAppBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val binding = ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AppViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = apps[position]
        val context = holder.binding.root.context

        holder.binding.appIcon.setImageDrawable(app.icon)
        holder.binding.appLabel.text = app.label
        holder.binding.lockSwitch.setOnCheckedChangeListener(null)
        holder.binding.lockSwitch.isChecked = app.locked
        holder.binding.lockSwitch.setOnCheckedChangeListener { _, isChecked ->
            app.locked = isChecked
            onToggle(app, isChecked)
        }

        holder.binding.btnRedirect.text = if (app.redirectTargetLabel != null) {
            context.getString(R.string.redirect_to_format, app.redirectTargetLabel)
        } else {
            context.getString(R.string.redirect_none_set)
        }
        holder.binding.btnRedirect.setOnClickListener { onRedirectClick(app) }

        holder.binding.btnOpenReal.setOnClickListener { onOpenRealClick(app) }
        holder.binding.btnClearCache.setOnClickListener { onClearCacheClick(app) }
    }

    override fun getItemCount(): Int = apps.size
}
