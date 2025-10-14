package model;

import java.math.BigDecimal;

public record Pension(
	long id,
	byte tipoPension,
	byte tipoPrograma,
	long nssTitular,
	long nssPagueseA,
	long nssBeneficiario,
	long cveParentesco,
	BigDecimal monto
) {}
