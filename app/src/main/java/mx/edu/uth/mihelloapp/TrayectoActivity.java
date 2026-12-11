package mx.edu.uth.mihelloapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Locale;

import androidx.annotation.NonNull;

import mx.edu.uth.mihelloapp.dto.Coordenada;
import mx.edu.uth.mihelloapp.dto.DetalleCoordenada;
import mx.edu.uth.mihelloapp.ws.CapturaService;
import mx.edu.uth.mihelloapp.ws.RetrofitClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TrayectoActivity extends AppCompatActivity {

    private EditText etTrayecto;
    private Button btnCaptura;
    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private boolean capturando = false;
    private String usuario;
    private String trayecto;
    private MapView map;
    private Polyline ruta;
    private Marker marcador;

    // Pide ubicación y notificaciones; si la ubicación fue concedida, arranca el servicio
    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado -> {
                        Boolean finaccess = resultado.get(
                                Manifest.permission.ACCESS_FINE_LOCATION);
                        if (Boolean.TRUE.equals(finaccess)) {
                            iniciarCaptura();
                        } else {
                            Toast.makeText(this,
                                    "Se necesita el permiso de ubicación",
                                    Toast.LENGTH_LONG).show();
                        }
                    });

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(this,
                getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_trayecto);

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(17.0);
        ruta = new Polyline();
        ruta.getOutlinePaint().setColor(0xFF6A1B9A);
        ruta.getOutlinePaint().setStrokeWidth(10f);
        map.getOverlays().add(ruta);
        marcador = new Marker(map);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        map.getOverlays().add(marcador);

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);

        // El usuario llega desde la pantalla de login: intent.putExtra("USUARIO", user)
        usuario = getIntent().getStringExtra("USUARIO");
        if (usuario == null) {
            usuario = "invitado";
        }

        btnCaptura.setOnClickListener(v -> {
            if (capturando) {
                detenerCaptura();
            } else {
                validarYComenzar();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (capturando) {
                    Toast.makeText(TrayectoActivity.this,
                            "Detén la captura antes de salir", Toast.LENGTH_SHORT).show();
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();

        // Si el servicio sigue capturando (ej. volviste desde la notificación), restaura la pantalla
        if (CapturaService.activo && !capturando) {
            capturando = true;
            trayecto = CapturaService.trayectoActual;
            etTrayecto.setText(trayecto);
            etTrayecto.setEnabled(false);
            btnCaptura.setText("Detener captura");
            tvEstado.setText("Capturando... puntos enviados: " + CapturaService.puntosTotales);
            // Trae del servidor todo el trayecto guardado hasta ahora
            cargarRutaDelServidor();
        }

        // Redibuja lo capturado mientras la pantalla no estaba visible
        ruta.setPoints(new java.util.ArrayList<>());
        for (double[] c : CapturaService.coordenadas) {
            ruta.addPoint(new GeoPoint(c[0], c[1]));
        }
        if (!CapturaService.coordenadas.isEmpty()) {
            double[] ult = CapturaService.coordenadas.get(CapturaService.coordenadas.size() - 1);
            mostrarUltima(ult[0], ult[1]);
        }
        map.invalidate();

        // Desde ahora el servicio nos avisa de cada coordenada nueva
        CapturaService.escucha = (lat, lon, puntos) -> runOnUiThread(() -> {
            ruta.addPoint(new GeoPoint(lat, lon));
            mostrarUltima(lat, lon);
            if (capturando) {
                tvEstado.setText("Capturando... puntos enviados: " + puntos);
            }
            map.invalidate();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        CapturaService.escucha = null; // evita referencias a una pantalla que ya no se ve
        map.onPause();
    }

    // Dibuja todo el trayecto que ya está guardado en el servidor (mismo servicio que usa MapaTrayectoActivity)
    private void cargarRutaDelServidor() {
        RetrofitClient.getApi().getCoordenadas(usuario, trayecto)
                .enqueue(new Callback<DetalleCoordenada>() {
                    @Override
                    public void onResponse(@NonNull Call<DetalleCoordenada> call,
                                           @NonNull Response<DetalleCoordenada> response) {
                        DetalleCoordenada body = response.body();
                        if (!response.isSuccessful() || body == null || !body.isEncontrado()
                                || body.getCoordenadas() == null || body.getCoordenadas().isEmpty()) {
                            return;
                        }
                        java.util.List<GeoPoint> puntos = new java.util.ArrayList<>();
                        for (Coordenada c : body.getCoordenadas()) {
                            puntos.add(new GeoPoint(c.getLatitud(), c.getLongitud()));
                        }
                        // Solo reemplaza si el servidor tiene más puntos que los que ya dibujamos
                        if (puntos.size() >= ruta.getActualPoints().size()) {
                            ruta.setPoints(puntos);
                            marcador.setPosition(puntos.get(puntos.size() - 1));
                            if (puntos.size() > 1) {
                                BoundingBox caja = BoundingBox.fromGeoPoints(puntos);
                                map.post(() -> map.zoomToBoundingBox(caja, true, 100));
                            }
                            map.invalidate();
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<DetalleCoordenada> call,
                                          @NonNull Throwable t) {
                        // Sin conexión: se queda con lo que ya hay en memoria
                    }
                });
    }

    private void mostrarUltima(double lat, double lon) {
        GeoPoint punto = new GeoPoint(lat, lon);
        marcador.setPosition(punto);
        map.getController().animateTo(punto);
        tvUltimaCoordenada.setText(String.format(Locale.US, "Ultima: %.7f, %.7f", lat, lon));
    }

    private void validarYComenzar() {
        trayecto = etTrayecto.getText().toString().trim();
        if (trayecto.isEmpty()) {
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        boolean ubicacionOk = ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean notifOk = ContextCompat.checkSelfPermission(this,
                Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;

        if (ubicacionOk && notifOk) {
            iniciarCaptura();
        } else {
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.POST_NOTIFICATIONS
            });
        }
    }

    private void iniciarCaptura() {
        LocationManager lm = getSystemService(LocationManager.class);
        if (lm == null || !lm.isLocationEnabled()) {
            Toast.makeText(this,
                    "Activa la ubicación (GPS) del celular y vuelve a intentar",
                    Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
            return;
        }

        // Usuario y trayecto viajan al servicio como Intent Extras
        Intent intent = new Intent(this, CapturaService.class);
        intent.putExtra(CapturaService.EXTRA_USUARIO, usuario);
        intent.putExtra(CapturaService.EXTRA_TRAYECTO, trayecto);
        ContextCompat.startForegroundService(this, intent);

        ruta.setPoints(new java.util.ArrayList<>()); // empieza una ruta nueva en el mapa
        map.invalidate();
        capturando = true;
        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener captura");
        tvEstado.setText("Capturando en segundo plano. Los puntos enviados se ven en la notificación");
        tvUltimaCoordenada.setText("Trayecto: " + trayecto);
    }

    private void detenerCaptura() {
        stopService(new Intent(this, CapturaService.class));
        capturando = false;
        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar captura");
        tvEstado.setText("Captura detenida");
    }
}
