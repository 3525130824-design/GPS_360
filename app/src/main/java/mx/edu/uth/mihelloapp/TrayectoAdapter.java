package mx.edu.uth.mihelloapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import mx.edu.uth.mihelloapp.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.ViewHolder> {

    public interface OnTrayectoClick {
        void onClick(Trayecto trayecto);
    }

    private final List<Trayecto> trayectos;
    private final OnTrayectoClick listener;

    public TrayectoAdapter(List<Trayecto> trayectos, OnTrayectoClick listener) {
        this.trayectos = trayectos;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View vista = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trayecto, parent, false);
        return new ViewHolder(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Trayecto trayecto = trayectos.get(position);
        holder.tvItemNombre.setText(trayecto.getNombre());
        holder.tvItemDetalle.setText(trayecto.getUsuario() + " · Puntos: " + trayecto.getPuntos());
        holder.itemView.setOnClickListener(v -> listener.onClick(trayecto));
    }

    @Override
    public int getItemCount() {
        return trayectos.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvItemNombre;
        final TextView tvItemDetalle;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvItemNombre = itemView.findViewById(R.id.tvItemNombre);
            tvItemDetalle = itemView.findViewById(R.id.tvItemDetalle);
        }
    }
}
