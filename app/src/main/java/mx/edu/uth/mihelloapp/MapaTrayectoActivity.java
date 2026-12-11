package mx.edu.uth.mihelloapp;

import android.os.Bundle;
import android.widget.Button;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

import mx.edu.uth.mihelloapp.dto.DetalleCoordenada;
import mx.edu.uth.mihelloapp.dto.Coordenada;
import mx.edu.uth.mihelloapp.dto.RespuestaEliminar;
import mx.edu.uth.mihelloapp.dto.Trayecto;
import mx.edu.uth.mihelloapp.ws.RetrofitClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;


public class MapaTrayectoActivity extends AppCompatActivity {

    private MapView map;
    private Button btnEliminar;
    private String usuario;
    private String nombre;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(this,
                getSharedPreferences("osmdroid", MODE_PRIVATE));
        Configuration.getInstance().setUserAgentValue(getPackageName());
        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_mapa_trayecto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        map.getController().setZoom(15.0);
        map.getController().setCenter(new GeoPoint(19.2863, -98.4275));

        usuario = getIntent().getStringExtra("USUARIO_TRAYECTO");
        nombre = getIntent().getStringExtra("NOMBRE_TRAYECTO");
        if (usuario == null || nombre == null) {
            Toast.makeText(this, "No se recibió el trayecto", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnEliminar = findViewById(R.id.btnEliminar);
        btnEliminar.setOnClickListener(v -> confirmarEliminar());

        Trayecto trayecto = new Trayecto();
        trayecto.setUsuario(usuario);
        trayecto.setNombre(nombre);
        dibujarRuta(trayecto);
    }

    @Override
    protected void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        map.onPause();
    }

    private void confirmarEliminar() {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar trayecto")
                .setMessage("¿Eliminar el trayecto \"" + nombre + "\"?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialog, which) -> eliminarTrayecto())
                .show();
    }

    private void eliminarTrayecto() {
        btnEliminar.setEnabled(false);
        RetrofitClient.getApi().eliminarTrayecto(usuario, nombre)
                .enqueue(new Callback<RespuestaEliminar>() {
                    @Override
                    public void onResponse(Call<RespuestaEliminar> call, Response<RespuestaEliminar> response) {
                        btnEliminar.setEnabled(true);
                        RespuestaEliminar body = response.body();
                        if (response.isSuccessful() && body != null && body.isEliminado()) {
                            Toast.makeText(MapaTrayectoActivity.this,
                                    "Trayecto eliminado", Toast.LENGTH_SHORT).show();
                            finish();          // la lista se recarga en su onResume()
                        } else if (response.code() == 404) {
                            Toast.makeText(MapaTrayectoActivity.this,
                                    "No se encontró el trayecto", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(MapaTrayectoActivity.this,
                                    "No se pudo eliminar (" + response.code() + ")", Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<RespuestaEliminar> call, Throwable t) {
                        btnEliminar.setEnabled(true);
                        Toast.makeText(MapaTrayectoActivity.this,
                                "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void dibujarRuta(Trayecto trayecto) {
        RetrofitClient.getApi()
                .getCoordenadas(trayecto.getUsuario(), trayecto.getNombre())
                .enqueue(new Callback<DetalleCoordenada>() {
                    @Override
                    public void onResponse(Call<DetalleCoordenada> call, Response<DetalleCoordenada> response) {
                        DetalleCoordenada body = response.body();
                        if (!response.isSuccessful() || body == null || !body.isEncontrado()
                                || body.getCoordenadas() == null || body.getCoordenadas().isEmpty()) {
                            Toast.makeText(MapaTrayectoActivity.this,
                                    "No se encontraron coordenadas", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        List<GeoPoint> puntos = new ArrayList<>();
                        for (Coordenada c : body.getCoordenadas()) {
                            puntos.add(new GeoPoint(c.getLatitud(), c.getLongitud()));
                        }

                        map.getOverlays().clear();                  // borra la ruta anterior

                        Polyline ruta = new Polyline();
                        ruta.setPoints(puntos);
                        ruta.getOutlinePaint().setColor(0xFF6A1B9A);
                        ruta.getOutlinePaint().setStrokeWidth(10f);
                        map.getOverlays().add(ruta);

                        Marker inicio = new Marker(map);
                        inicio.setPosition(puntos.get(0));
                        inicio.setTitle("Inicio");
                        inicio.setIcon(ContextCompat.getDrawable(MapaTrayectoActivity.this, R.drawable.ic_inicio));
                        inicio.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
                        map.getOverlays().add(inicio);

                        Marker fin = new Marker(map);
                        fin.setPosition(puntos.get(puntos.size() - 1));
                        fin.setTitle("Fin");
                        fin.setIcon(ContextCompat.getDrawable(MapaTrayectoActivity.this, R.drawable.ic_fin));
                        fin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);                                
                        map.getOverlays().add(fin);

                        if (puntos.size() > 1) {
                            BoundingBox caja = BoundingBox.fromGeoPoints(puntos);
                            map.post(() -> map.zoomToBoundingBox(caja, true, 100));
                        } else {
                            map.getController().setCenter(puntos.get(0));
                        }
                        map.invalidate();
                    }

                    @Override
                    public void onFailure(Call<DetalleCoordenada> call, Throwable t) {
                        Toast.makeText(MapaTrayectoActivity.this,
                                "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }




}