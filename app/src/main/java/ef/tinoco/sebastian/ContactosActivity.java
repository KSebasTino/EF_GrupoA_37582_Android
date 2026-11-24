package ef.tinoco.sebastian;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.text.InputType;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ContactosActivity extends AppCompatActivity {

    public static final int MAX_CONTACTOS = 5;
    private static final String TAG = "ContactosActivity";

    private TextView tvContador;
    private RecyclerView recyclerContactos;
    private ContactosAdapter adapter;
    private final List<Contacto> listaContactos = new ArrayList<>();

    private DatabaseReference userContactosRef;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contactos);

        tvContador = findViewById(R.id.tv_contador_contactos);
        Button btnAgregar = findViewById(R.id.btn_agregar_contacto);
        recyclerContactos = findViewById(R.id.recycler_contactos);

        recyclerContactos.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ContactosAdapter(listaContactos, new ContactosAdapter.OnContactoClickListener() {
            @Override
            public void onEdit(Contacto contacto) {
                mostrarDialogoContacto(contacto);
            }

            @Override
            public void onDelete(Contacto contacto) {
                eliminarContacto(contacto);
            }
        });
        recyclerContactos.setAdapter(adapter);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        userId = (user != null) ? user.getUid() : "invitado_demo";
        userContactosRef = FirebaseDatabase.getInstance().getReference("users").child(userId).child("contactos");

        cargarContactos();

        btnAgregar.setOnClickListener(v -> {
            if (listaContactos.size() >= MAX_CONTACTOS) {
                Toast.makeText(this, "⚠️ No se pueden registrar más de 5 contactos de confianza.", Toast.LENGTH_LONG).show();
            } else {
                mostrarDialogoContacto(null);
            }
        });
    }

    private void cargarContactos() {
        userContactosRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                listaContactos.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Contacto c = ds.getValue(Contacto.class);
                    if (c != null) {
                        listaContactos.add(c);
                    }
                }
                actualizarUI();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error cargando contactos", error.toException());
            }
        });
    }

    private void actualizarUI() {
        adapter.notifyDataSetChanged();
        tvContador.setText(String.format(Locale.getDefault(), "Contactos registrados: %d / %d", listaContactos.size(), MAX_CONTACTOS));
    }

    private void mostrarDialogoContacto(Contacto contactoExistente) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(contactoExistente == null ? "Agregar Contacto de Confianza" : "Editar Contacto");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 20);

        final EditText etNombre = new EditText(this);
        etNombre.setHint("Nombre del contacto");
        if (contactoExistente != null) etNombre.setText(contactoExistente.getNombre());
        layout.addView(etNombre);

        final EditText etTelefono = new EditText(this);
        etTelefono.setHint("Número de teléfono (ej. 987654321)");
        etTelefono.setInputType(InputType.TYPE_CLASS_PHONE);
        if (contactoExistente != null) etTelefono.setText(contactoExistente.getTelefono());
        layout.addView(etTelefono);

        builder.setView(layout);

        builder.setPositiveButton("Guardar", (dialog, which) -> {
            String nombre = etNombre.getText().toString().trim();
            String telefono = etTelefono.getText().toString().trim();

            if (nombre.isEmpty() || telefono.isEmpty()) {
                Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
                return;
            }

            if (contactoExistente == null) {
                // Agregar nuevo
                if (listaContactos.size() >= MAX_CONTACTOS) {
                    Toast.makeText(this, "⚠️ Has alcanzado el límite máximo de 5 contactos de confianza.", Toast.LENGTH_LONG).show();
                    return;
                }

                String id = userContactosRef.push().getKey();
                String fecha = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
                Contacto nuevo = new Contacto(id, nombre, telefono, true, fecha);

                if (id != null) {
                    userContactosRef.child(id).setValue(nuevo).addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Contacto guardado.", Toast.LENGTH_SHORT).show();
                        enviarInvitacionSMS(telefono, nombre);
                    });
                }
            } else {
                // Editar existente
                contactoExistente.setNombre(nombre);
                contactoExistente.setTelefono(telefono);
                userContactosRef.child(contactoExistente.getId()).setValue(contactoExistente).addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Contacto actualizado.", Toast.LENGTH_SHORT).show();
                });
            }
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void eliminarContacto(Contacto contacto) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar Contacto")
                .setMessage("¿Deseas eliminar a " + contacto.getNombre() + " de tus contactos de confianza?")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    userContactosRef.child(contacto.getId()).removeValue().addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Contacto eliminado.", Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void enviarInvitacionSMS(String telefono, String nombre) {
        String mensaje = "Hola " + nombre + ", te agregué como mi contacto de confianza para emergencias. Confirma mediante este enlace: https://ef-tinoco-sebastian.web.app/confirm?phone=" + telefono;
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setData(Uri.parse("sms:" + telefono));
            intent.putExtra("sms_body", mensaje);
            startActivity(intent);
            Toast.makeText(this, "Enlace de confirmación preparado por SMS", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Log.e(TAG, "Error enviando SMS", e);
        }
    }
}
