package datasource;

import java.util.function.Consumer;

import model.Pension;

public interface PensionCatalogReader {

	void forEach(Consumer<Pension> sink);
}
