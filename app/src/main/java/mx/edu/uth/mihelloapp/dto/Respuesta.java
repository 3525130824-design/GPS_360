package mx.edu.uth.mihelloapp.dto;

public class Respuesta {

    private boolean guardado;
    private String  mensaje;

    private int trayecto_id;

    public boolean isGuardado() {
        return guardado;
    }

    public void setGuardado(boolean guardado) {
        this.guardado = guardado;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public int getTrayecto_id() {
        return trayecto_id;
    }

    public void setTrayecto_id(int trayecto_id) {
        this.trayecto_id = trayecto_id;
    }
}
