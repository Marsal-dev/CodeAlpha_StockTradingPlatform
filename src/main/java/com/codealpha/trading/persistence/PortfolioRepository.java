package com.codealpha.trading.persistence;

import com.codealpha.trading.model.Portfolio;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** Saves and loads the portfolio and last market prices using Java serialization. */
public final class PortfolioRepository {

    /** What gets written to disk. */
    public record SavedState(Portfolio portfolio, Map<String, BigDecimal> prices) implements Serializable {
        private static final long serialVersionUID = 1L;
    }

    private final Path file;

    public PortfolioRepository(Path file) {
        this.file = file;
    }

    public boolean exists() {
        return Files.exists(file);
    }

    public void save(SavedState state) throws IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(file))) {
            out.writeObject(state);
        }
    }

    public SavedState load() throws IOException {
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(file))) {
            return (SavedState) in.readObject();
        } catch (ClassNotFoundException | ClassCastException e) {
            throw new IOException("Saved file is not a valid portfolio: " + e.getMessage(), e);
        }
    }
}
