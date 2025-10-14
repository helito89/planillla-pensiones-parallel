package util;

import java.math.BigDecimal;

/**
 * Utilidades para convertir valores NUMERIC(p,0) provenientes de SQL a tipos primitivos Java,
 * con validación exacta (sin pérdida de información).
 *
 * Todas las conversiones lanzan IllegalArgumentException si el valor es nulo
 * y envuelven ArithmeticException con IllegalStateException cuando no cabe
 * en el tipo de destino.
 */
public class SqlNumeric {
	
	private SqlNumeric() {}
	
	// ┏━━━━━━━━━━┓
	// ┃   BYTE   ┃
	// ┗━━━━━━━━━━┛
	
    // Convierte NUMERIC(p,0) a byte, lanzando excepción si no cabe.
    public static byte toByteExact(BigDecimal v) {
        if (v == null) { 
        	throw new IllegalArgumentException("Valor no puede ser nulo");
        }
        // ArithmeticException si no cabe o tiene parte fraccionaria
        return v.byteValueExact();
    }

    // Lee NUMERIC(p,0) pasado como BigDecimal y se asegura que alcance en un 'byte'
    public static byte getByteExact(BigDecimal v) {
        try {
            return toByteExact(v);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException("Valor no cabe en byte: " + v, ex);
        }
    }

	// ┏━━━━━━━━━┓
	// ┃   INT   ┃
	// ┗━━━━━━━━━┛
	
    // Convierte NUMERIC(p,0) a int, lanzando excepción si no cabe.
    public static int toIntExact(BigDecimal v) {
        if (v == null) {
        	throw new IllegalArgumentException("Valor no puede ser nulo");
        }
        // ArithmeticException si no cabe o tiene parte fraccionaria
        return v.intValueExact();
    }

    // Lee NUMERIC(p,0) pasado como BigDecimal y se asegura que alcance en un 'int'
    public static int getIntExact(BigDecimal v) {
        try {
            return toIntExact(v);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException("Valor no cabe en int: " + v, ex);
        }
    }

	// ┏━━━━━━━━━━┓
	// ┃   LONG   ┃
	// ┗━━━━━━━━━━┛
	
    // Convierte NUMERIC(p,0) a long, lanzando excepcion si no cabe.
    public static long toLongExact(BigDecimal v) {
        if (v == null) {
        	throw new IllegalArgumentException("Valor no puede ser nulo");
        }
        // ArithmeticException si no cabe o tiene parte fraccionaria
        return v.longValueExact();
    }

    // Lee NUMERIC(p,0) pasado como BigDecimal y se asegura que alcance en un 'long'
    public static long getLongExact(BigDecimal v) {
        try {
            return toLongExact(v);
        } catch (ArithmeticException ex) {
            throw new IllegalStateException("Valor no cabe en long: " + v, ex);
        }
    }	

}
