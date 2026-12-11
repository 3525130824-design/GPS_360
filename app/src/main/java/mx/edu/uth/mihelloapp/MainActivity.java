package mx.edu.uth.mihelloapp;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import mx.edu.uth.mihelloapp.dto.Usuario;
import mx.edu.uth.mihelloapp.ws.RetrofitClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {


    private EditText etUsuario, etPassword;
    private Button btnLogin;



    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        etUsuario = findViewById(R.id.etUsuario);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnLogin.setOnClickListener(v -> {
            String user = etUsuario.getText().toString().trim();
            String pass = etPassword.getText().toString().trim();
            if (user.isEmpty()) {
                etUsuario.setError("Campo requerido");
                return;
            }
            if (pass.isEmpty()) {
                etPassword.setError("Campo requerido");
                return;
            }
            login(user, pass);
        });


    }

    private void login(String user, String pass) {
        btnLogin.setEnabled(false);
        RetrofitClient.getApi().login(user, pass).enqueue(new Callback<Usuario>() {
            @Override
            public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                btnLogin.setEnabled(true);
                Usuario usuario = response.body();

                if (!response.isSuccessful() || usuario == null) {
                    Toast.makeText(MainActivity.this, "Error del servidor", Toast.LENGTH_LONG).show();
                    return;
                }

                if (usuario.acceso) {
                    String nombreCompleto = usuario.nombre + " " + usuario.apellidoPaterno + " " + usuario.apellidoMaterno;
                    Toast.makeText(MainActivity.this, "Bienvenido " + nombreCompleto, Toast.LENGTH_LONG).show();

                    Intent intent = new Intent(MainActivity.this, MenuPrincipalActivity.class);
                    intent.putExtra("USUARIO", user);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(MainActivity.this, "Credenciales incorrectas", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<Usuario> call, Throwable t) {
                btnLogin.setEnabled(true);
                Toast.makeText(MainActivity.this, "Error de conexión: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }




}