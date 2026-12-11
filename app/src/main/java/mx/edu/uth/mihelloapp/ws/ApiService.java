package mx.edu.uth.mihelloapp.ws;

import mx.edu.uth.mihelloapp.dto.Respuesta;
import mx.edu.uth.mihelloapp.dto.RespuestaEliminar;
import mx.edu.uth.mihelloapp.dto.DetalleTrayecto;
import mx.edu.uth.mihelloapp.dto.DetalleCoordenada;
import mx.edu.uth.mihelloapp.dto.Usuario;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface ApiService {
    @GET("api.php")
    Call<Usuario> login(
            @Query("username") String username,
            @Query("password") String password
    );

    @POST("guardar_coordenada.php")
    Call<Respuesta> guardarCoordenada(
            @Query("usuario") String usuario,
            @Query("trayecto") String trayecto,
            @Query("latitud") double latitud,
            @Query("longitud") double longitud
    );

    @GET("listar_trayectos.php")
    Call<DetalleTrayecto> getTrayectos();

    @GET("obtener_coordenadas.php")
    Call<DetalleCoordenada> getCoordenadas( @Query("usuario") String usuario,
                                          @Query("trayecto") String trayecto);

    @GET("eliminar_trayecto.php")
    Call<RespuestaEliminar> eliminarTrayecto(@Query("usuario") String usuario,
                                             @Query("trayecto") String trayecto);


}