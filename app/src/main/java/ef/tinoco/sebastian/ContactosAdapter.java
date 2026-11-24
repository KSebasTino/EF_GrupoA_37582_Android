package ef.tinoco.sebastian;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ContactosAdapter extends RecyclerView.Adapter<ContactosAdapter.ContactoViewHolder> {

    public interface OnContactoClickListener {
        void onEdit(Contacto contacto);
        void onDelete(Contacto contacto);
    }

    private final List<Contacto> contactos;
    private final OnContactoClickListener listener;

    public ContactosAdapter(List<Contacto> contactos, OnContactoClickListener listener) {
        this.contactos = contactos;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ContactoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contacto, parent, false);
        return new ContactoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContactoViewHolder holder, int position) {
        Contacto contacto = contactos.get(position);
        holder.tvNombre.setText(contacto.getNombre());
        holder.tvTelefono.setText(contacto.getTelefono());
        holder.tvEstado.setText(contacto.isConfirmado() ? "✅ Confirmado" : "⏳ Invitación Enviada (Pendiente)");

        holder.btnEditar.setOnClickListener(v -> listener.onEdit(contacto));
        holder.btnEliminar.setOnClickListener(v -> listener.onDelete(contacto));
    }

    @Override
    public int getItemCount() {
        return contactos.size();
    }

    static class ContactoViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvTelefono, tvEstado;
        ImageButton btnEditar, btnEliminar;

        public ContactoViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tv_nombre);
            tvTelefono = itemView.findViewById(R.id.tv_telefono);
            tvEstado = itemView.findViewById(R.id.tv_estado);
            btnEditar = itemView.findViewById(R.id.btn_editar);
            btnEliminar = itemView.findViewById(R.id.btn_eliminar);
        }
    }
}
