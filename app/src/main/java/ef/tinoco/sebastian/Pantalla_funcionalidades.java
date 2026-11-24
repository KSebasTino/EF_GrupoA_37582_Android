package ef.tinoco.sebastian;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Pantalla_funcionalidades extends AppCompatActivity {

    private static final String TAG = "PantallaFuncionalidades";
    private static final int LOCATION_PERMISSION_REQUEST = 100;
    private static final String CHANNEL_ID = "panic_channel";

    private EditText direccionField, tipoCrimenField, descripcionField;
    private Button btnRegistrarDenuncia, btnPanico;

    private DatabaseReference denunciasRef;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pantalla_funcionalidades);

        // Firebase y ubicación
        denunciasRef = FirebaseDatabase.getInstance().getReference();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // UI
        direccionField = findViewById(R.id.direccion);
        tipoCrimenField = findViewById(R.id.tipo_crimen);
        descripcionField = findViewById(R.id.descripcion_crimen);
        btnRegistrarDenuncia = findViewById(R.id.btn_registrar_denuncia);
        btnPanico = findViewById(R.id.btn_panico);

        createNotificationChannel();

        btnRegistrarDenuncia.setOnClickListener(v -> registrarDenuncia());
        btnPanico.setOnClickListener(v -> activarBotonPanico());
    }

    private void registrarDenuncia() {
        String direccion = direccionField.getText().toString().trim();
        String tipoCrimen = tipoCrimenField.getText().toString().trim();
        String descripcion = descripcionField.getText().toString().trim();

        if (direccion.isEmpty() || tipoCrimen.isEmpty() || descripcion.isEmpty()) {
            Toast.makeText(this, "Por favor completa todos los campos.", Toast.LENGTH_SHORT).show();
            return;
        }

        String fechaHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        Map<String, Object> denuncia = new HashMap<>();
        denuncia.put("direccion", direccion);
        denuncia.put("tipo_crimen", tipoCrimen);
        denuncia.put("descripcion", descripcion);
        denuncia.put("fecha_hora", fechaHora);

        denunciasRef.child("denuncias").push().setValue(denuncia)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Denuncia registrada correctamente.", Toast.LENGTH_SHORT).show();
                        limpiarCampos();
                    } else {
                        Exception e = task.getException();
                        Log.e(TAG, "Error al registrar la denuncia", e);
                        Toast.makeText(this, "Error al registrar la denuncia: " + (e != null ? e.getMessage() : ""), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void limpiarCampos() {
        direccionField.setText("");
        tipoCrimenField.setText("");
        descripcionField.setText("");
    }

    // 🚨 BOTÓN DE PÁNICO
    private void activarBotonPanico() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                procesarAlertaPanico(location);
            } else {
                // Intentar obtener ubicación actual si la última conocida es nula
                CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                        .addOnSuccessListener(currentLocation -> {
                            procesarAlertaPanico(currentLocation);
                        })
                        .addOnFailureListener(e -> {
                            procesarAlertaPanico(null);
                        });
            }
        }).addOnFailureListener(e -> {
            procesarAlertaPanico(null);
        });
    }

    private void procesarAlertaPanico(Location location) {
        enviarNotificacionEmergencia(location);
        guardarAlertaEnFirebase(location);
    }

    private void enviarNotificacionEmergencia(Location location) {
        String ubicacionTexto = (location != null) ?
                String.format(Locale.getDefault(), "Lat: %.5f, Lon: %.5f", location.getLatitude(), location.getLongitude()) :
                "Ubicación no disponible";

        String mensaje = "¡Botón de pánico activado!\nUbicación: " + ubicacionTexto;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("🚨 Emergencia detectada")
                .setContentText("Se ha activado el botón de pánico.")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(mensaje))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            notificationManager.notify(1, builder.build());
        }

        Toast.makeText(this, "Notificación de emergencia generada.", Toast.LENGTH_SHORT).show();
    }

    private void guardarAlertaEnFirebase(Location location) {
        String fechaHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        Map<String, Object> alerta = new HashMap<>();
        if (location != null) {
            alerta.put("latitud", location.getLatitude());
            alerta.put("longitud", location.getLongitude());
        } else {
            alerta.put("latitud", 0.0);
            alerta.put("longitud", 0.0);
            alerta.put("nota", "Ubicación GPS no disponible");
        }
        alerta.put("fecha_hora", fechaHora);

        denunciasRef.child("alertas_panic").push().setValue(alerta)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "🚨 ¡Alerta de pánico enviada a Firebase!", Toast.LENGTH_LONG).show();
                    Log.d(TAG, "Alerta de pánico guardada correctamente en Firebase");
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al guardar alerta en Firebase", e);
                    Toast.makeText(this, "Error de Firebase: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Canal de Pánico";
            String description = "Notificaciones de emergencia";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    // Resultado de permisos
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            activarBotonPanico();
        } else {
            Toast.makeText(this, "Permiso de ubicación denegado.", Toast.LENGTH_SHORT).show();
        }
    }
}