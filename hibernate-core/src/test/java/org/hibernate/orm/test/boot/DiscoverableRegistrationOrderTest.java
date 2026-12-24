package org.hibernate.orm.test.boot;

import java.util.BitSet;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import org.hibernate.annotations.EmbeddableInstantiatorRegistration;
import org.hibernate.annotations.TypeRegistration;
import org.hibernate.boot.MetadataSources;
import org.hibernate.mapping.Component;
import org.hibernate.mapping.PersistentClass;
import org.hibernate.orm.test.mapping.basic.bitset.BitSetUserType;
import org.hibernate.orm.test.mapping.embeddable.strategy.instantiator.registered.Name;
import org.hibernate.orm.test.mapping.embeddable.strategy.instantiator.registered.NameInstantiator;
import org.hibernate.testing.orm.junit.ServiceRegistry;
import org.hibernate.testing.orm.junit.ServiceRegistryScope;
import org.hibernate.type.CustomType;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

@ServiceRegistry
class DiscoverableRegistrationOrderTest {
	enum SourceOrder { HOLDER_FIRST, ENTITY_FIRST }

	@ParameterizedTest
	@EnumSource(SourceOrder.class)
	void registeredUserType(SourceOrder order, ServiceRegistryScope scope) {
		var entity = buildEntityMapping( FlagSet.class, order, scope );
		var type = assertInstanceOf( CustomType.class, entity.getProperty( "flags" ).getType() );
		assertInstanceOf( BitSetUserType.class, type.getUserType() );
	}

	@ParameterizedTest
	@EnumSource(SourceOrder.class)
	void registeredEmbeddableInstantiator(SourceOrder order, ServiceRegistryScope scope) {
		var entity = buildEntityMapping( Contact.class, order, scope );
		var component = assertInstanceOf( Component.class, entity.getProperty( "name" ).getValue() );
		assertEquals( NameInstantiator.class, component.getCustomInstantiator() );
	}

	private static PersistentClass buildEntityMapping(Class<?> entityType, SourceOrder order, ServiceRegistryScope scope) {
		var sources = new MetadataSources( scope.getRegistry() );
		if ( order == SourceOrder.HOLDER_FIRST ) {
			sources.addAnnotatedClass( Registrations.class ).addAnnotatedClass( entityType );
		}
		else {
			sources.addAnnotatedClass( entityType ).addAnnotatedClass( Registrations.class );
		}
		return sources.buildMetadata().getEntityBinding( entityType.getName() );
	}

	@Entity(name = "FlagSet")
	static class FlagSet {
		@Id
		int id;
		BitSet flags;
	}

	@Entity(name = "Contact")
	static class Contact {
		@Id
		int id;
		@Embedded
		Name name;
	}

	@TypeRegistration(basicClass = BitSet.class, userType = BitSetUserType.class)
	@EmbeddableInstantiatorRegistration(embeddableClass = Name.class, instantiator = NameInstantiator.class)
	static class Registrations {
	}
}
