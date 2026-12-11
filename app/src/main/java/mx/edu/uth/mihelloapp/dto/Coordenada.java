package mx.edu.uth.mihelloapp.dto;

public class Coordenada {

    private double latitud;
    private double longitud;

    private String registrado_en;


    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        this.longitud = longitud;
    }

    public String getRegistrado_en() {
        return registrado_en;
    }

    public void setRegistrado_en(String registrado_en) {
        this.registrado_en = registrado_en;
    }
}
