package db;


import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.crypto.SecretKey;
import javax.sql.DataSource;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Arrays;
import java.util.Objects;

/**
 * Proveedor de parámetros de conexión JDBC para SQL Server con dos modos:
 *  - KERBEROS (Integrated Security)
 *  - USER_PASSWORD_PKCS12 (usuario + password tomado de un keystore PKCS#12)
 *
 * Genera la URL JDBC adecuada según el modo elegido.
 */
public final class DbConnectionParamProvider {

	public enum AuthMode {
		KERBEROS,			  // Integrated Security (JavaKerberos)
		USER_PASSWORD_PKCS12   // Usuario + password desde PKCS#12
	}

	// --------- Parámetros base ---------
	private final String host;
	private final int port;
	private final String database;
	private final boolean encrypt;				  // true recomendado
	private final boolean trustServerCertificate;   // true si no usas CA pública/privada válida
	private final boolean readOnlyIntent;		   // applicationIntent=ReadOnly
	private final boolean responseBufferingAdaptive;// responseBuffering=adaptive

	// --------- Autenticación ---------
	private final AuthMode mode;

	// Kerberos (no requiere usuario/clave aquí)
	// Puedes agregar campos opcionales si necesitas realm/SPN específicos.

	// User+Password (password viene de PKCS#12)
	private final String username;
	private char[] password; // se puede limpiar con destroy()

	// --------- Constructores ---------

	/** Modo Kerberos / Integrated Security (sin usuario/clave). */
	public DbConnectionParamProvider(
			String host,
			int port,
			String database,
			boolean encrypt,
			boolean trustServerCertificate,
			boolean readOnlyIntent,
			boolean responseBufferingAdaptive
	) {
		this.mode = AuthMode.KERBEROS;
		this.host = Objects.requireNonNull(host);
		this.port = port;
		this.database = Objects.requireNonNull(database);
		this.encrypt = encrypt;
		this.trustServerCertificate = trustServerCertificate;
		this.readOnlyIntent = readOnlyIntent;
		this.responseBufferingAdaptive = responseBufferingAdaptive;
		this.username = null;
		this.password = null;
	}

	/**
	 * Modo Usuario + Password: obtiene la clave desde un keystore PKCS#12.
	 *
	 * @param username					Usuario de BD (login SQL)
	 * @param pkcs12Path				Ruta al .p12
	 * @param pkcs12StorePass			Password del keystore (se limpia al terminar)
	 * @param secretAlias				Alias del SecretKey que contiene la contraseña
	 * @param host						Host SQL Server
	 * @param port						Puerto
	 * @param database					Base de datos
	 * @param encrypt					encrypt=true recomendado
	 * @param trustServerCertificate	true si no validas contra tu CA
	 * @param readOnlyIntent			applicationIntent=ReadOnly
	 * @param responseBufferingAdaptive	responseBuffering=adaptive
	 */
	public DbConnectionParamProvider(
			String username,
			Path pkcs12Path,
			char[] pkcs12StorePass,
			String secretAlias,
			String host,
			int port,
			String database,
			boolean encrypt,
			boolean trustServerCertificate,
			boolean readOnlyIntent,
			boolean responseBufferingAdaptive
	) {
		this.mode = AuthMode.USER_PASSWORD_PKCS12;
		this.host = Objects.requireNonNull(host);
		this.port = port;
		this.database = Objects.requireNonNull(database);
		this.encrypt = encrypt;
		this.trustServerCertificate = trustServerCertificate;
		this.readOnlyIntent = readOnlyIntent;
		this.responseBufferingAdaptive = responseBufferingAdaptive;
		this.username = Objects.requireNonNull(username);

		// Carga del password desde PKCS#12
		this.password = loadPasswordFromPkcs12(pkcs12Path, pkcs12StorePass, secretAlias);
		// Limpia el store pass en memoria
		if (pkcs12StorePass != null) Arrays.fill(pkcs12StorePass, '\0');
	}


	
	/** Devuelve la URL JDBC completa acorde al modo de autenticación. */
	public String jdbcUrl() {
		StringBuilder url = new StringBuilder()
				.append("jdbc:sqlserver://").append(host).append(":").append(port).append(";")
				.append("databaseName=").append(database).append(";");

		if (encrypt) url.append("encrypt=true;");
		if (trustServerCertificate) url.append("trustServerCertificate=true;");
		if (responseBufferingAdaptive) url.append("responseBuffering=adaptive;");
		if (readOnlyIntent) url.append("applicationIntent=ReadOnly;");

		if (mode == AuthMode.KERBEROS) {
			// Kerberos con el driver MS: JavaKerberos es más portable que NativeAuthentication.
			url.append("integratedSecurity=true;")
			   .append("authenticationScheme=JavaKerberos;");
		} else {
			// USER/PASS: la autenticación la proveen username/password en Hikari (no en URL)
			// Se puede incluir en la URL, pero es mejor pasarlo por HikariConfig.
		}

		return url.toString();
	}

	/** Devuelve el usuario (solo para USER_PASSWORD_PKCS12). */
	public String username() {
		return (this.mode == AuthMode.USER_PASSWORD_PKCS12) ? username : null;
	}

	/** Devuelve la contraseña (solo para USER_PASSWORD_PKCS12). */
	public char[] password() {
		return (this.mode == AuthMode.USER_PASSWORD_PKCS12) ? password: null;
	}

	/** Limpia de memoria el password si existe. */
	public void destroy() {
		if (password != null) {
			Arrays.fill(password, '\0');
			password = null;
		}
	}

	/** Crea un HikariDataSource ya listo con flags sensatos para lectura masiva. */
	public DataSource toReadOnlyDataSource(int maxPoolSize) {
		HikariConfig cfg = new HikariConfig();
		cfg.setJdbcUrl(jdbcUrl());
		cfg.setReadOnly(true);
		cfg.setAutoCommit(false);		// ayuda a algunos drivers con fetch por cursor
		cfg.setMaximumPoolSize(Math.max(1, maxPoolSize));
		cfg.setMinimumIdle(1);
		cfg.setConnectionTimeout(20_000);
		cfg.setIdleTimeout(60_000);
		cfg.setMaxLifetime(30 * 60_000);

		// User/Pass solo si aplica:
		if (mode == AuthMode.USER_PASSWORD_PKCS12) {
			cfg.setUsername(username);
			cfg.setPassword(password == null ? null : new String(password));
		}

		// Micro opt (no todos los drivers lo usan):
		cfg.addDataSourceProperty("cachePrepStmts", "true");
		cfg.addDataSourceProperty("prepStmtCacheSize", "256");
		cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

		return new HikariDataSource(cfg);
	}


	private static char[] loadPasswordFromPkcs12(Path ksPath, char[] storePass, String alias) {
		Objects.requireNonNull(ksPath, "La ruta al almacén PKCS12 no puede ser nula.");
		Objects.requireNonNull(storePass, "La contraseña del almacén PKCS12 no puede ser nula.");
		Objects.requireNonNull(alias, "El alias de a buscar en el almacén no puede ser nulo.");

		try (InputStream is = Files.newInputStream(ksPath)) {
			KeyStore ks = KeyStore.getInstance("PKCS12");
		
			ks.load(is, storePass);
			var key = ks.getKey(alias, storePass);
			if (key == null) {
				throw new IllegalStateException("SecretKey no encontrado en PKCS#12. Alias=" + alias);
			}
			if (!(key instanceof SecretKey)) {
				throw new IllegalStateException("Entrada no es SecretKey. Alias=" + alias);
			}
			// Convierte el SecretKey en la password en claro.
			// (Asumimos que el SecretKey almacenó el password como bytes)
			return new String(((SecretKey) key).getEncoded()).toCharArray();
		} catch (Exception e) {
			throw new RuntimeException("Error leyendo PKCS#12", e);
		}
	}
}
