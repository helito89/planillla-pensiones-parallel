package runtime;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import model.Ciudadano;

public class CiudadanoCatalogo {

	private final Map<Long, Ciudadano> ciudadanosPorNss;


    public CiudadanoCatalogo(Map<Long, Ciudadano> c) {
        this.ciudadanosPorNss = Collections.unmodifiableMap(new HashMap<>(c));
    }

    public Map<Long, Ciudadano> ciudadanosByNss() {
    	return this.ciudadanosPorNss;
    }
    
}
