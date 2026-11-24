package ef.tinoco.sebastian;

import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class PerfilMedicoActivity extends AppCompatActivity {

    private static final String TAG = "PerfilMedicoActivity";

    private EditText etAlergias, etGrupoSanguineo, etCondiciones, etDomicilio;
    private DatabaseReference perfilRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil_medico);

        etAlergias = findViewById(R.id.et_alergias);
        etGrupoSanguineo = findViewById(R.id.et_grupo_sanguineo);
        etCondiciones = findViewById(R.id.et_condiciones);
        etDomicilio = findViewById(R.id.et_domicilio);
        Button btnGuardar = findViewById(R.id.btn_guardar_perfil_medico);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String userId = (user != null) ? user.getUid() : "invitado_demo";

        perfilRef = FirebaseDatabase.getInstance().getReference("users").child(userId).child("perfil_medico");

        cargarPerfilMedico();

        btnGuardar.setOnClickListener(v -> guardarPerfilMedico());
    }

    private void cargarPerfilMedico() {
        perfilRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    PerfilMedico perfil = snapshot.getValue(PerfilMedico.class);
                    if (perfil != null) {
                        etAlergias.setText(perfil.getAlergias());
                        etGrupoSanguineo.setText(perfil.getGrupoSanguineo());
                        etCondiciones.setText(perfil.getCondicionesMedicas());
                        etDomicilio.setText(perfil.getDomicilio());
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error cargando perfil médico", error.toException());
            }
        });
    }

    private void guardarPerfilMedico() {
        String alergias = etAlergias.getText().toString().trim();
        String grupoSanguineo = etGrupoSanguineo.getText().toString().trim();
        String condiciones = etCondiciones.getText().toString().trim();
        String domicilio = etDomicilio.getText().toString().trim();

        PerfilMedico perfil = new PerfilMedico(alergias, grupoSanguineo, condiciones, domicilio);

        perfilRef.setValue(perfil).addOnSuccessListener(unused -> {
            Toast.makeText(this, "✅ Perfil médico guardado de forma segura.", Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(e -> {
            Toast.makeText(this, "Error guardando perfil médico: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }
}
