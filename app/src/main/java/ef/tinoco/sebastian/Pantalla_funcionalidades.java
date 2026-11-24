package ef.tinoco.sebastian;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.SystemClock;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Pantalla_funcionalidades extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 100;
    private static final String CHANNEL_ID = "panic_channel";

    private EditText direccionField, tipoCrimenField, descripcionField;
    private Button btnRegistrarDenuncia, btnPanico, btnCancelarPin, btnIrContactos, btnIrPerfilMedico, btnCerrarSesion;
    private TextView tvEstadoAlerta;

    private DatabaseReference dbRef;
    private FusedLocationProviderClient fusedLocationClient;

    private String userId;
    private String currentAlertaKey = null;

    // Gestos de Botón de Pánico
    private int clickCount = 0;
    private long lastClickTime = 0;
    private CountDownTimer countDownTimer;
    private AlertDialog countdownDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pantalla_funcionalidades);

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        userId = (user != null) ? user.getUid() : "invitado_demo";

        dbRef = FirebaseDatabase.getInstance().getReference();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Componentes UI
        tvEstadoAlerta = findViewById(R.id.tv_estado_alerta);
        btnPanico = findViewById(R.id.btn_panico);
        btnCancelarPin = findViewById(R.id.btn_cancelar_pin);
        btnIrContactos = findViewById(R.id.btn_ir_contactos);
        btnIrPerfilMedico = findViewById(R.id.btn_ir_perfil_medico);
        direccionField = findViewById(R.id.direccion);
        tipoCrimenField = findViewById(R.id.tipo_crimen);
        descripcionField = findViewById(R.id.descripcion_crimen);
        btnRegistrarDenuncia = findViewById(R.id.btn_registrar_denuncia);
        btnCerrarSesion = findViewById(R.id.btn_cerrar_sesion);

        createNotificationChannel();

        // HU05: Detector de Gestos
        // 1. Pulsación prolongada de 2 segundos
        btnPanico.setOnLongClickListener(v -> {
            iniciarProcesoBotonPanico();
            return true;
        });

        // 2. 3 toques rápidos consecutivos (en menos de 1.5 segundos)
        btnPanico.setOnClickListener(v -> {
            long now = SystemClock.uptimeMillis();
            if (now - lastClickTime < 1500) {
                clickCount++;
            } else {
                clickCount = 1;
            }
            lastClickTime = now;

            if (clickCount >= 3) {
                clickCount = 0;
                iniciarProcesoBotonPanico();
            } else {
                Toast.makeText(this, "Toque " + clickCount + "/3 para pánico (o mantén presionado 2s)", Toast.LENGTH_SHORT).show();
            }
        });

        // HU08: Desactivar alerta con PIN
        btnCancelarPin.setOnClickListener(v -> mostrarDialogoIngresoPin());

        // Accesos rápidos
        btnIrContactos.setOnClickListener(v -> startActivity(new Intent(this, ContactosActivity.class)));
        btnIrPerfilMedico.setOnClickListener(v -> startActivity(new Intent(this, PerfilMedicoActivity.class)));

        btnRegistrarDenuncia.setOnClickListener(v -> registrarDenuncia());
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());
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
        denuncia.put("usuarioId", userId);

        dbRef.child("denuncias").push().setValue(denuncia)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, "Denuncia registrada correctamente.", Toast.LENGTH_SHORT).show();
                        direccionField.setText("");
                        tipoCrimenField.setText("");
                        descripcionField.setText("");
                    } else {
                        Toast.makeText(this, "Error al registrar la denuncia.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    // 🚨 HU05: PROCESO BOTÓN DE PÁNICO CON CUENTA REGRESIVA DE 5 SEGUNDOS
    private void iniciarProcesoBotonPanico() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
            return;
        }

        mostrarDialogoCuentaRegresiva();
    }

    private void mostrarDialogoCuentaRegresiva() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🚨 ALERTA DE PÁNICO EN CURSO");
        builder.setCancelable(false);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 30, 40, 30);

        final TextView tvContador = new TextView(this);
        tvContador.setTextSize(24);
        tvContador.setTextColor(Color.RED);
        tvContador.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        tvContador.setText("La emergencia se enviará en 5 segundos...");
        layout.addView(tvContador);

        builder.setView(layout);

        builder.setNegativeButton("✖️ CANCELAR (Falsa Alarma)", (dialog, which) -> {
            if (countDownTimer != null) countDownTimer.cancel();
            Toast.makeText(this, "❌ Alerta cancelada. No se envió ningún reporte.", Toast.LENGTH_SHORT).show();
        });

        countdownDialog = builder.create();
        countdownDialog.show();

        countDownTimer = new CountDownTimer(5000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long segundos = (millisUntilFinished / 1000) + 1;
                tvContador.setText("🚨 Enviando emergencia en " + segundos + " s...\n¡Presiona Cancelar si fue un error!");
            }

            @Override
            public void onFinish() {
                if (countdownDialog != null && countdownDialog.isShowing()) {
                    countdownDialog.dismiss();
                }
                dispararAlertaOficial();
            }
        }.start();
    }

    @SuppressLint("MissingPermission")
    private void dispararAlertaOficial() {
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                ejecutarDisparoAlerta(location);
            } else {
                CancellationTokenSource tokenSource = new CancellationTokenSource();
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.getToken())
                        .addOnSuccessListener(this::ejecutarDisparoAlerta)
                        .addOnFailureListener(e -> ejecutarDisparoAlerta(null));
            }
        }).addOnFailureListener(e -> ejecutarDisparoAlerta(null));
    }

    private void ejecutarDisparoAlerta(Location location) {
        enviarNotificacionEmergencia(location);

        // HU04: Cargar perfil médico si existe para adjuntarlo a la alerta activa
        dbRef.child("users").child(userId).child("perfil_medico")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        PerfilMedico perfil = snapshot.getValue(PerfilMedico.class);
                        guardarAlertaEnFirebase(location, perfil);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        guardarAlertaEnFirebase(location, null);
                    }
                });
    }

    private void guardarAlertaEnFirebase(Location location, PerfilMedico perfilMedico) {
        String fechaHora = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
        Map<String, Object> alerta = new HashMap<>();
        if (location != null) {
            alerta.put("latitud", location.getLatitude());
            alerta.put("longitud", location.getLongitude());
        } else {
            alerta.put("latitud", 0.0);
            alerta.put("longitud", 0.0);
            alerta.put("nota_ubicacion", "Ubicación no disponible");
        }
        alerta.put("fecha_hora", fechaHora);
        alerta.put("usuarioId", userId);
        alerta.put("estado", "Activa"); // HU05 & HU08
        alerta.put("origen", "usuario");

        // HU04: El perfil médico sólo se adjunta mientras la alerta esté activa (estado != Cerrada)
        if (perfilMedico != null) {
            Map<String, Object> datosMedicosMap = new HashMap<>();
            datosMedicosMap.put("alergias", perfilMedico.getAlergias());
            datosMedicosMap.put("grupo_sanguineo", perfilMedico.getGrupoSanguineo());
            datosMedicosMap.put("condiciones", perfilMedico.getCondicionesMedicas());
            datosMedicosMap.put("domicilio", perfilMedico.getDomicilio());
            alerta.put("perfil_medico_emergencia", datosMedicosMap);
        }

        DatabaseReference alertaPushRef = dbRef.child("alertas_panic").push();
        currentAlertaKey = alertaPushRef.getKey();

        alertaPushRef.setValue(alerta)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "🚨 ¡ALERTA ACTIVADA Y REGISTRADA EN CENTRAL!", Toast.LENGTH_LONG).show();
                    actualizarEstadoUIPanicoActivo(true);
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Error enviando alerta: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // 🛑 HU08: CANCELACIÓN / CIERRE DE ALERTA CON PIN DE 4 DÍGITOS
    private void mostrarDialogoIngresoPin() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("🔑 Desactivar Alerta - Ingresa tu PIN");
        builder.setMessage("Ingresa tu PIN secreto de 4 dígitos registrado para detener la alerta.");

        final EditText etPin = new EditText(this);
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        etPin.setHint("PIN de 4 dígitos");

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 20, 40, 20);
        layout.addView(etPin);
        builder.setView(layout);

        builder.setPositiveButton("Desactivar", (dialog, which) -> {
            String pinIngresado = etPin.getText().toString().trim();
            validarYDesactivarAlertaConPin(pinIngresado);
        });

        builder.setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss());
        builder.show();
    }

    private void validarYDesactivarAlertaConPin(String pinIngresado) {
        if (pinIngresado.length() != 4) {
            Toast.makeText(this, "❌ PIN inválido. Debe contener 4 dígitos.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Obtener hash almacenado del usuario
        dbRef.child("users").child(userId).child("pin_hash")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        String storedPinHash = snapshot.getValue(String.class);

                        // Si no tiene PIN registrado, validar contra un PIN default "1234" o el ingresado
                        boolean esValido = (storedPinHash != null) ?
                                SecurityUtils.validatePin(pinIngresado, storedPinHash) :
                                pinIngresado.equals("1234");

                        if (esValido) {
                            cerrarAlertaOficialmente();
                        } else {
                            Toast.makeText(Pantalla_funcionalidades.this, "❌ PIN incorrecto. La alerta continúa ACTIVA.", Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(Pantalla_funcionalidades.this, "Error de verificación de PIN", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void cerrarAlertaOficialmente() {
        String fechaCierre = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());

        Map<String, Object> actualizaciones = new HashMap<>();
        actualizaciones.put("estado", "Cerrada"); // HU08
        actualizaciones.put("origen", "usuario"); // HU08
        actualizaciones.put("fecha_cierre", fechaCierre);
        // HU04: Al pasar a Cerrada, se retira la visualización del perfil médico
        actualizaciones.put("perfil_medico_emergencia", null);

        if (currentAlertaKey != null) {
            dbRef.child("alertas_panic").child(currentAlertaKey).updateChildren(actualizaciones);
        }

        actualizarEstadoUIPanicoActivo(false);
        Toast.makeText(this, "✅ Alerta deshabilitada y pasada a estado 'Cerrada'.", Toast.LENGTH_LONG).show();
    }

    private void actualizarEstadoUIPanicoActivo(boolean activo) {
        if (activo) {
            tvEstadoAlerta.setText("🚨 ESTADO: ALERTA DE PÁNICO ACTIVADA");
            tvEstadoAlerta.setTextColor(Color.RED);
            btnCancelarPin.setVisibility(View.VISIBLE);
        } else {
            tvEstadoAlerta.setText("Estado actual: Normal (Sin emergencias)");
            tvEstadoAlerta.setTextColor(Color.GREEN);
            btnCancelarPin.setVisibility(View.GONE);
            currentAlertaKey = null;
        }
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

    private void cerrarSesion() {
        FirebaseAuth.getInstance().signOut();
        Toast.makeText(this, "Sesión cerrada.", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            iniciarProcesoBotonPanico();
        } else {
            Toast.makeText(this, "Permiso de ubicación denegado.", Toast.LENGTH_SHORT).show();
        }
    }
}
