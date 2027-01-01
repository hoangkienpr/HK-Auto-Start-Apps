package com.hk.autostartapps

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AppAdapter(
    private val apps: List<AppModel>,
    private val onSelectionChanged: (AppModel, Boolean) -> Unit
) : RecyclerView.Adapter<AppAdapter.AppViewHolder>() {

    class AppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivIcon: ImageView = itemView.findViewById(R.id.ivAppIcon)
        val tvName: TextView = itemView.findViewById(R.id.tvAppName)
        val tvPackage: TextView = itemView.findViewById(R.id.tvPackageName)
        val checkBox: CheckBox = itemView.findViewById(R.id.checkboxApp)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return AppViewHolder(view)
    }

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = apps[position]
        holder.tvName.text = app.appName
        holder.tvPackage.text = app.packageName
        if (app.icon != null) {
            holder.ivIcon.setImageDrawable(app.icon)
        } else {
            holder.ivIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        }

        holder.checkBox.isChecked = app.isSelected

        // D-pad focus & click support for Android TV
        holder.itemView.isFocusable = true
        holder.itemView.isClickable = true

        val toggleSelection = {
            app.isSelected = !app.isSelected
            holder.checkBox.isChecked = app.isSelected
            onSelectionChanged(app, app.isSelected)
        }

        holder.checkBox.setOnClickListener {
            app.isSelected = holder.checkBox.isChecked
            onSelectionChanged(app, app.isSelected)
        }

        holder.itemView.setOnClickListener {
            toggleSelection()
        }
    }

    override fun getItemCount(): Int = apps.size
}
