package ef.tinoco.sebastian;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class ConfigurarPinActivity extends AppCompatActivity {

    private EditText etNuevoPin, etConfirmarPin;
    private DatabaseReference userRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_configurar_pin);

        etNuevoPin = findViewById(R.id.et_nuevo_pin);
        etConfirmarPin = findViewById(R.id.et_confirmar_pin);
        Button btnGuardarPin = findViewById(R.id.btn_guardar_pin);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String userId = (user != null) ? user.getUid() : "invitado_demo";

        userRef = FirebaseDatabase.getInstance().getReference("users").child(userId);

        btnGuardarPin.setOnClickListener(v -> guardarNuevoPin());
    }

    private void guardarNuevoPin() {
        String pinNuevo = etNuevoPin.getText().toString().trim();
        String pinConfirmar = etConfirmarPin.getText().toString().trim();

        if (pinNuevo.isEmpty() || pinConfirmar.isEmpty()) {
            Toast.makeText(this, "Por favor ingresa y confirma tu PIN de 4 dígitos.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (pinNuevo.length() != 4 || pinConfirmar.length() != 4) {
            Toast.makeText(this, "El PIN debe tener exactamente 4 dígitos.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!pinNuevo.equals(pinConfirmar)) {
            Toast.makeText(this, "Los PIN ingresados no coinciden.", Toast.LENGTH_SHORT).show();
            return;
        }

        // HU08 & HU17: Generar hash SHA-256 del PIN de 4 dígitos
        String hashedPin = SecurityUtils.hashPin(pinNuevo);

        userRef.child("pin_hash").setValue(hashedPin)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "🔑 ¡PIN de seguridad configurado exitosamente!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error guardando PIN: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}
