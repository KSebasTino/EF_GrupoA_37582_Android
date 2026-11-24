package ef.tinoco.sebastian;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class MainActivity extends AppCompatActivity {

    public static final int MAX_INTENTOS_FALLIDOS = 5;
    private static final String PREFS_NAME = "AuthPrefs";
    private static final String KEY_INTENTOS = "intentos_fallidos";
    private static final String KEY_BLOQUEADO_HASTA = "bloqueado_hasta";

    private FirebaseAuth mAuth;
    private EditText emailField, passwordField, pinField;
    private CheckBox cbLey29733;
    private Button registerButton, loginButton;
    private TextView tvIntentosMensaje;

    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);

        // HU02: Sesión persistente - Auto Login si ya hay usuario autenticado
        if (mAuth.getCurrentUser() != null && !estaCuentaBloqueada()) {
            irAPantallaPrincipal();
            return;
        }

        setContentView(R.layout.activity_main);

        emailField = findViewById(R.id.email);
        passwordField = findViewById(R.id.password);
        pinField = findViewById(R.id.pin_seguridad);
        cbLey29733 = findViewById(R.id.cb_ley29733);
        registerButton = findViewById(R.id.register);
        loginButton = findViewById(R.id.login);
        tvIntentosMensaje = findViewById(R.id.tv_intentos_mensaje);

        actualizarEstadoBloqueoUI();

        registerButton.setOnClickListener(v -> {
            String email = emailField.getText().toString().trim();
            String password = passwordField.getText().toString().trim();
            String pin = pinField.getText().toString().trim();
            boolean aceptoTerminos = cbLey29733.isChecked();
            registerUser(email, password, pin, aceptoTerminos);
        });

        loginButton.setOnClickListener(v -> {
            String email = emailField.getText().toString().trim();
            String password = passwordField.getText().toString().trim();
            loginUser(email, password);
        });
    }

    private void registerUser(String email, String password, String pin, boolean aceptoTerminos) {
        if (email.isEmpty() || password.isEmpty() || pin.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos (email, contraseña y PIN de 4 dígitos).", Toast.LENGTH_SHORT).show();
            return;
        }

        if (pin.length() != 4) {
            Toast.makeText(this, "El PIN de seguridad debe tener exactamente 4 dígitos.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!aceptoTerminos) {
            Toast.makeText(this, "Debes aceptar el tratamiento de datos personales conforme a la Ley N.° 29733.", Toast.LENGTH_LONG).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            // HU08 & HU17: Guardar hash SHA-256 del PIN de 4 dígitos
                            String hashedPin = SecurityUtils.hashPin(pin);
                            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(user.getUid());
                            userRef.child("pin_hash").setValue(hashedPin);
                            userRef.child("consentimiento_ley29733").setValue(true);
                        }
                        Toast.makeText(MainActivity.this, "¡Registro exitoso!", Toast.LENGTH_SHORT).show();
                        resetearIntentosFallidos();
                        irAPantallaPrincipal();
                    } else {
                        Toast.makeText(MainActivity.this, "Registro fallido: " + (task.getException() != null ? task.getException().getMessage() : ""), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loginUser(String email, String password) {
        if (estaCuentaBloqueada()) {
            Toast.makeText(this, "🚫 Cuenta bloqueada temporalmente por 5 intentos fallidos. Intenta más tarde.", Toast.LENGTH_LONG).show();
            actualizarEstadoBloqueoUI();
            return;
        }

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Ingresa tu email y contraseña.", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        resetearIntentosFallidos();
                        Toast.makeText(MainActivity.this, "¡Inicio de sesión exitoso!", Toast.LENGTH_SHORT).show();
                        irAPantallaPrincipal();
                    } else {
                        registrarIntentoFallido();
                    }
                });
    }

    private boolean estaCuentaBloqueada() {
        long bloqueadoHasta = prefs.getLong(KEY_BLOQUEADO_HASTA, 0);
        if (System.currentTimeMillis() < bloqueadoHasta) {
            return true;
        }
        int intentos = prefs.getInt(KEY_INTENTOS, 0);
        return intentos >= MAX_INTENTOS_FALLIDOS;
    }

    private void registrarIntentoFallido() {
        int intentos = prefs.getInt(KEY_INTENTOS, 0) + 1;
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_INTENTOS, intentos);

        if (intentos >= MAX_INTENTOS_FALLIDOS) {
            // Bloqueo temporal por 5 minutos (300,000 ms)
            long tiempoBloqueo = System.currentTimeMillis() + (5 * 60 * 1000);
            editor.putLong(KEY_BLOQUEADO_HASTA, tiempoBloqueo);
            Toast.makeText(this, "🚨 Has superado los 5 intentos fallidos. Tu cuenta ha sido bloqueada por 5 minutos.", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "Credenciales incorrectas. Intento " + intentos + " de " + MAX_INTENTOS_FALLIDOS, Toast.LENGTH_SHORT).show();
        }
        editor.apply();
        actualizarEstadoBloqueoUI();
    }

    private void resetearIntentosFallidos() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(KEY_INTENTOS, 0);
        editor.putLong(KEY_BLOQUEADO_HASTA, 0);
        editor.apply();
        actualizarEstadoBloqueoUI();
    }

    private void actualizarEstadoBloqueoUI() {
        if (tvIntentosMensaje == null) return;
        if (estaCuentaBloqueada()) {
            tvIntentosMensaje.setVisibility(View.VISIBLE);
            tvIntentosMensaje.setText("⚠️ Cuenta bloqueada temporalmente tras 5 intentos fallidos consecutivo.");
            loginButton.setEnabled(false);
        } else {
            int intentos = prefs.getInt(KEY_INTENTOS, 0);
            if (intentos > 0) {
                tvIntentosMensaje.setVisibility(View.VISIBLE);
                tvIntentosMensaje.setText("Intentos fallidos: " + intentos + " / " + MAX_INTENTOS_FALLIDOS);
            } else {
                tvIntentosMensaje.setVisibility(View.GONE);
            }
            loginButton.setEnabled(true);
        }
    }

    private void irAPantallaPrincipal() {
        Intent intent = new Intent(MainActivity.this, Pantalla_funcionalidades.class);
        startActivity(intent);
        finish();
    }
}
