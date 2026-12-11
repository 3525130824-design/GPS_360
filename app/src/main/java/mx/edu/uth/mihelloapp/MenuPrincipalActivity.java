package mx.edu.uth.mihelloapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MenuPrincipalActivity extends AppCompatActivity {

    private Button btnCapturarTrayecto, btnListaTrayectos;
    private String usuario;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_menu_principal);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // El usuario llega desde la pantalla de login: intent.putExtra("USUARIO", user)
        usuario = getIntent().getStringExtra("USUARIO");

        btnCapturarTrayecto = findViewById(R.id.btnCapturarTrayecto);
        btnListaTrayectos = findViewById(R.id.btnListaTrayectos);

        btnCapturarTrayecto.setOnClickListener(v -> {
            Intent intent = new Intent(this, TrayectoActivity.class);
            intent.putExtra("USUARIO", usuario);
            startActivity(intent);
        });

        btnListaTrayectos.setOnClickListener(v ->
                startActivity(new Intent(this, ConsultarTrayectosActivity.class)));
    }
}
