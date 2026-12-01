package com.example.applocker

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.applocker.databinding.ItemAppBinding

class AppListAdapter(
    private val apps: MutableList<AppInfo>,
    private val onToggle: (AppInfo, Boolean) -> Unit,
    private val onDisguiseClick: (AppInfo) -> Unit,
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

        holder.binding.btnDisguise.text = if (app.hasNotesDisguise) {
            context.getString(R.string.btn_remove_disguise)
        } else {
            context.getString(R.string.btn_assign_disguise)
        }
        holder.binding.btnDisguise.setOnClickListener { onDisguiseClick(app) }

        holder.binding.btnClearCache.setOnClickListener { onClearCacheClick(app) }
    }

    override fun getItemCount(): Int = apps.size

    /** Not Defteri simgesi başka bir uygulamaya atandığında tüm liste güncellensin diye. */
    fun refreshDisguiseFlags(assignedPackage: String?) {
        apps.forEach { it.hasNotesDisguise = it.packageName == assignedPackage }
        notifyDataSetChanged()
    }
}
