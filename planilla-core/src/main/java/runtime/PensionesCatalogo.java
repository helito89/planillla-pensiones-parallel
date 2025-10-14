package runtime;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import model.Pension;

public class PensionesCatalogo {

	private final Map<Long, Pension> pensionesPorId;


    public PensionesCatalogo(Map<Long, Pension> c) {
        this.pensionesPorId = Collections.unmodifiableMap(new HashMap<>(c));
    }

    public Map<Long, Pension> pensionesPorId() {
    	return this.pensionesPorId;
    }
    
	
}
