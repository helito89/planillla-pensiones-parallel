import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.function.Consumer;

import javax.sql.DataSource;

import datasource.CiudadanoCatalogReader;
import model.Ciudadano;


public final class JdbcCiudadanoCatalogReader implements CiudadanoCatalogReader {

    private final DataSource dataSource;
    

    public JdbcCiudadanoCatalogReader(DataSource dataSource) {
        this.dataSource = dataSource;
    }


	@Override
	public void forEach(Consumer<Ciudadano> sink) {
        final String sql = "SELECT nss, nombres, apellidos FROM ciudadanos WITH (NOLOCK)";

        try (Connection con = this.dataSource.getConnection()) {
            con.setReadOnly(true);
            try (PreparedStatement ps = con.prepareStatement(
                    sql, 
                    ResultSet.TYPE_FORWARD_ONLY, 
                    ResultSet.CONCUR_READ_ONLY)) {

            	ps.setFetchDirection(ResultSet.FETCH_FORWARD);
                ps.setFetchSize(5_000);

                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        long nss = rs.getLong(1);
                        String nombres = rs.getString(2);
                        String apellidos = rs.getString(3);
                        sink.accept(new Ciudadano(nss, nombres, apellidos));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Leyendo ciudadanos", e);
        }
    }		

    
}
