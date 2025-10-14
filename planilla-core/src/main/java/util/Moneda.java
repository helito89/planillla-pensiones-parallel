package util;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public class Moneda {

	private Moneda() {}

	// Escala fija de 2 decimales
	public static final int SCALE = 2;

	// Modo de redondeo establecido 
	public static final RoundingMode RM = RoundingMode.HALF_UP;

	/** Contexto para operaciones intermedias (útil en multiplicaciones/divisiones). */
	public static final MathContext MC = MathContext.DECIMAL128;

	// Retornar cero con la escala correcta
	public static BigDecimal zero() {
		return BigDecimal.ZERO.setScale(SCALE, RM);
	}

	// Normaliza la escala a 2 decimales 
	public static BigDecimal normaliza(BigDecimal v) {
		if (v == null) return null;
		return (v.scale() == SCALE) ? v : v.setScale(SCALE, RM);
	}

	// Suma segura con escala final 
	public static BigDecimal add(BigDecimal a, BigDecimal b) {
		if (a == null) a = zero();
		if (b == null) b = zero();
		return a.add(b, MC).setScale(SCALE, RM);
	}

	// Resta segura con escala final 
	public static BigDecimal sub(BigDecimal a, BigDecimal b) {
		if (a == null) a = zero();
		if (b == null) b = zero();
		return a.subtract(b, MC).setScale(SCALE, RM);
	}

	// Multiplicacion
	public static BigDecimal mul(BigDecimal a, BigDecimal b) {
		if (a == null || b == null) return zero();
		return a.multiply(b, MC).setScale(SCALE, RM);
	}

	// Division
	public static BigDecimal div(BigDecimal a, BigDecimal b) {
		if (a == null || b == null) return zero();
		return a.divide(b, SCALE, RM);
	}

	/**
	 * Valida que un valir 'v' cabe en NUMERIC(p, 2) con precision 'p'.
	 * Ej.: NUMERIC(9, 2) -> p = 9 -> rango entero permitido [-9_999_999.99, 9_999_999.99]
	 */
	public static boolean fitsInFieldWithPrecision(BigDecimal v, int p) {
		if (v == null) return true;
		BigDecimal nv = normaliza(v); // asegura escala 2
		// dígitos totales permitidos = precision; 2 son decimales -> enteros = precision - 2
		int intDigits = p - SCALE;
		if (intDigits <= 0) return false;
		BigDecimal maxAbs = BigDecimal.TEN.pow(intDigits).subtract(new BigDecimal("0.01"));
		return nv.abs().compareTo(maxAbs) <= 0;
	}

}
