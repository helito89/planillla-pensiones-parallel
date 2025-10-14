package datasource;

import java.util.function.Consumer;

import model.Ciudadano;

public interface CiudadanoCatalogReader {
    void forEach(Consumer<Ciudadano> sink);
}
