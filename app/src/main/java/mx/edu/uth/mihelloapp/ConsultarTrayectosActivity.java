package mx.edu.uth.mihelloapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import mx.edu.uth.mihelloapp.dto.DetalleTrayecto;
import mx.edu.uth.mihelloapp.dto.Trayecto;
import mx.edu.uth.mihelloapp.ws.RetrofitClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ConsultarTrayectosActivity extends AppCompatActivity {

    private RecyclerView rvTrayectos;
    private TrayectoAdapter adapter;

    private List<Trayecto> trayectos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_consulta);
        rvTrayectos = findViewById(R.id.rvTrayectos);
        ViewCompat.setOnApplyWindowInsetsListener(rvTrayectos, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        adapter = new TrayectoAdapter(trayectos, trayecto -> {
            Intent intent = new Intent(this, MapaTrayectoActivity.class);
            intent.putExtra("USUARIO_TRAYECTO", trayecto.getUsuario());
            intent.putExtra("NOMBRE_TRAYECTO", trayecto.getNombre());
            startActivity(intent);
        });
        rvTrayectos.setLayoutManager(new LinearLayoutManager(this));
        rvTrayectos.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        cargarTrayectos();      // también al regresar del mapa, por si se eliminó un trayecto
    }

    private void cargarTrayectos() {
        RetrofitClient.getApi().getTrayectos().enqueue(new Callback<DetalleTrayecto>() {
            @Override
            public void onResponse(Call<DetalleTrayecto> call, Response<DetalleTrayecto> response) {
                DetalleTrayecto body = response.body();
                if (response.isSuccessful() && body != null && body.isEncontrado()
                        && body.getTrayectos() != null) {
                    trayectos.clear();
                    trayectos.addAll(body.getTrayectos());
                    adapter.notifyDataSetChanged();
                } else {
                    if (response.isSuccessful() && body != null) {
                        trayectos.clear();      // el servidor respondió y ya no hay trayectos
                        adapter.notifyDataSetChanged();
                    }
                    Toast.makeText(ConsultarTrayectosActivity.this,
                            "No hay trayectos", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<DetalleTrayecto> call, Throwable t) {
                Toast.makeText(ConsultarTrayectosActivity.this,
                        "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
