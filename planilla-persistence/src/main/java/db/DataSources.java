package db;


import javax.sql.DataSource;

public final class DataSources {

	private DataSources() {}

	public static DataSource sqlServerReadOnly() {
		DbConnectionParamProvider dbparam = new DbConnectionParamProvider (
			"INSS-DESA11.internal.inss.org",
			1433,
			"TURING_DB",
			true,
			true,
			true,
			true
			);
		
		return dbparam.toReadOnlyDataSource(6);
	}

	
}
