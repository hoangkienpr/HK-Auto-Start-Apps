package com.hk.autostartapps

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class SelectedAppAdapter(
    private val selectedApps: List<AppModel>,
    private val onAppClick: (AppModel) -> Unit
) : RecyclerView.Adapter<SelectedAppAdapter.SelectedAppViewHolder>() {

    class SelectedAppViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivIcon: ImageView = itemView.findViewById(R.id.ivSelectedIcon)
        val tvName: TextView = itemView.findViewById(R.id.tvSelectedName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SelectedAppViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_selected_app, parent, false)
        return SelectedAppViewHolder(view)
    }

    override fun onBindViewHolder(holder: SelectedAppViewHolder, position: Int) {
        val app = selectedApps[position]
        holder.tvName.text = app.appName
        if (app.icon != null) {
            holder.ivIcon.setImageDrawable(app.icon)
        } else {
            holder.ivIcon.setImageResource(android.R.drawable.sym_def_app_icon)
        }

        holder.itemView.isFocusable = true
        holder.itemView.isClickable = true

        holder.itemView.setOnClickListener {
            onAppClick(app)
        }
    }

    override fun getItemCount(): Int = selectedApps.size
}
