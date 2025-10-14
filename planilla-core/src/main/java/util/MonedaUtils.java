package util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Objects;

public final class MonedaUtils {
	
	private MonedaUtils() {}
	

	public static long bigDecimalToCents(BigDecimal value) {
		if (value == null) return 0L;
		BigDecimal cents = value.setScale(2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
		return cents.longValueExact();
	}

	public static BigDecimal centsToBigDecimal(long cents) {
		return BigDecimal.valueOf(cents).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
	}

	/** Prorratea un monto `totalCents` entre n partes y reparte el resto por prioridad. */
	public static long[] proratear(long totalCentavos, int partes) {
		long[] resultado = new long[partes];
		long base = totalCentavos / partes;
		long remanete = totalCentavos - base * partes;
		for (int i = 0; i < partes; i++) {
			resultado[i] = base + (i < remanete ? 1 : 0);
		}
		return resultado;
	}

    /**
     * Divide:
     *   value = (numerator * 10^{-numeratorScale}) / (denominator * 10^{-denominatorScale})
     * y devuelve el resultado como un long escalado a resultScale (es decir:
     * return = round(value * 10^{resultScale})).
     *
     * Ejemplo de uso:
     *   // numerator = 1000 (10.00 si numeratorScale=2)
     *   // denominator = 3 (si denominatorScale=0)
     *   // resultScale = 2  -> queremos resultado en centavos
     *   divideAndRound(1000, 2, 3, 0, 2, RoundingMode.HALF_UP) => 333  (3.33)
     *
     * @param numerator valor entero (unscaled)
     * @param numeratorScale número de decimales implícitos del numerador (>= 0)
     * @param denominator valor entero (unscaled)
     * @param denominatorScale número de decimales implícitos del denominador (>= 0)
     * @param resultScale decimales deseados en el resultado (>= 0)
     * @param roundingMode modo de redondeo (no nulo)
     * @return resultado como long escalado a resultScale (puede lanzar ArithmeticException si no cabe en long)
     * @throws ArithmeticException si denominator == 0 o si resultado no cabe en long
     */
    public static long divideAndRound(long numerator,
                                      int numeratorScale,
                                      long denominator,
                                      int denominatorScale,
                                      int resultScale,
                                      RoundingMode roundingMode) {
        Objects.requireNonNull(roundingMode, "roundingMode no puede ser null");
        if (denominator == 0L) throw new ArithmeticException("Divisor no puede ser cero");
        if (numeratorScale < 0 || denominatorScale < 0 || resultScale < 0)
            throw new IllegalArgumentException("Scales debe ser >= 0");

        // Construimos:
        // resultUnscaled = round( (numerator * 10^{denominatorScale + resultScale}) / (denominator * 10^{numeratorScale}) )
        BigInteger num = BigInteger.valueOf(numerator)
                .multiply(BigInteger.TEN.pow(denominatorScale + resultScale));
        BigInteger den = BigInteger.valueOf(denominator)
                .multiply(BigInteger.TEN.pow(numeratorScale));

        BigInteger[] qr = num.divideAndRemainder(den);
        BigInteger quotient = qr[0];
        BigInteger remainder = qr[1];

        if (remainder.equals(BigInteger.ZERO)) {
            return quotient.longValueExact();
        }

        // Determinar si incrementamos el cociente (en dirección del signo del resultado)
        int sign = quotient.signum() == 0 ? (BigInteger.valueOf(numerator).signum() * BigInteger.valueOf(denominator).signum()) : quotient.signum();
        BigInteger remAbs = remainder.abs();
        BigInteger denAbs = den.abs();
        boolean increment = shouldIncrement(remAbs, denAbs, quotient.abs(), sign, roundingMode);

        if (!increment) return quotient.longValueExact();
        BigInteger adjusted = quotient.add(BigInteger.valueOf(sign >= 0 ? 1L : -1L));
        return adjusted.longValueExact();
    }

    private static boolean shouldIncrement(BigInteger remAbs, BigInteger denAbs, BigInteger quotientAbs,
                                           int sign, RoundingMode roundingMode) {
        switch (roundingMode) {
            case DOWN: // hacia 0 -> nunca incrementa
                return false;
            case UP: // away from zero -> siempre si hay resto
                return true;
            case CEILING: // hacia +infinito
                return sign >= 0;
            case FLOOR: // hacia -infinito
                return sign < 0;
            case HALF_UP: {
                // 2*rem >= den -> increment
                return remAbs.shiftLeft(1).compareTo(denAbs) >= 0;
            }
            case HALF_DOWN: {
                // 2*rem > den -> increment (ties go down)
                return remAbs.shiftLeft(1).compareTo(denAbs) > 0;
            }
            case HALF_EVEN: {
                BigInteger twice = remAbs.shiftLeft(1);
                int cmp = twice.compareTo(denAbs);
                if (cmp > 0) return true;
                if (cmp < 0) return false;
                // tie exacto: incrementar sólo si el cociente actual es impar (hacer par)
                return quotientAbs.testBit(0); // true si impar
            }
            default:
                // comportamientos no listados: usar HALF_UP por defecto
                return remAbs.shiftLeft(1).compareTo(denAbs) >= 0;
        }
    }

    /** Sobrecarga sencilla si ambos operandos no tienen scale (scale = 0). */
    public static long divideAndRound(long numerator, long denominator, int resultScale, RoundingMode roundingMode) {
        return divideAndRound(numerator, 0, denominator, 0, resultScale, roundingMode);
    }
}
