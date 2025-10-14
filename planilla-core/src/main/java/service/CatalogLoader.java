package service;

import java.util.HashMap;
import java.util.Map;

import datasource.CiudadanoCatalogReader;
import datasource.PensionCatalogReader;
import model.Ciudadano;
import model.Pension;
import runtime.CiudadanoCatalogo;
import runtime.PensionesCatalogo;

public class CatalogLoader {

    private final CiudadanoCatalogReader ciudadanoReader;
    private final PensionCatalogReader pensionReader;

    public CatalogLoader(
    		CiudadanoCatalogReader c, 
    		PensionCatalogReader p) {

    	this.ciudadanoReader = c;
        this.pensionReader = p;
    }

    public CiudadanoCatalogo cargarCiudadano(int recordCount) {
    	
        Map<Long, Ciudadano> ciudadanos = new HashMap<>(recordCount);
        ciudadanoReader.forEach(ci -> ciudadanos.put(ci.nss(), ci));

        return new CiudadanoCatalogo(ciudadanos);
    }	
	
    public PensionesCatalogo cargarPensiones(int recordCount) {
        Map<Long, Pension> pensiones = new HashMap<>(recordCount);
        pensionReader.forEach(pe -> pensiones.put(pe.id(), pe));

        return new PensionesCatalogo(pensiones);
    }	
	
}
