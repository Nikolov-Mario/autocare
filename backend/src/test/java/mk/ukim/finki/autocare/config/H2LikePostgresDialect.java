package mk.ukim.finki.autocare.config;

import org.hibernate.dialect.DatabaseVersion;
import org.hibernate.dialect.H2Dialect;
import org.hibernate.dialect.NullOrdering;
import org.hibernate.engine.jdbc.dialect.spi.DialectResolutionInfo;

/**
 * The tests' H2 dialect. The test database URL has {@code DEFAULT_NULL_ORDERING=HIGH}, so H2 sorts empty values
 * as the largest, as PostgreSQL does. Hibernate's own H2 dialect assumes the opposite, and leaves out a
 * "nulls last" that the code asks for whenever it thinks that is already the default: the customers list sorted
 * by email descending then put the empty emails first. This dialect tells Hibernate the truth.
 * <p>
 * Set in {@code application-test.properties}; the app itself runs on PostgreSQL with Hibernate's own dialect.
 */
public class H2LikePostgresDialect extends H2Dialect {

    public H2LikePostgresDialect() {
    }

    public H2LikePostgresDialect(DialectResolutionInfo info) {
        super(info);
    }

    public H2LikePostgresDialect(DatabaseVersion version) {
        super(version);
    }

    @Override
    public NullOrdering getNullOrdering() {
        return NullOrdering.GREATEST;
    }
}
