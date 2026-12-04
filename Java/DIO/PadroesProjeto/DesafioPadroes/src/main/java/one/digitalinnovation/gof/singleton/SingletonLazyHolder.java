package one.digitalinnovation.gof.singleton;

/**
 * Singleton "Lazy Holder": criação preguiçosa e thread-safe garantida pelo carregamento de classes.
 *
 * @see <a href="https://stackoverflow.com/a/24018148">Referência</a>
 */
public class SingletonLazyHolder {

	private static class InstanceHolder {
		public static SingletonLazyHolder instancia = new SingletonLazyHolder();
	}

	private SingletonLazyHolder() {
		super();
	}

	public static SingletonLazyHolder getInstancia() {
		return InstanceHolder.instancia;
	}
}
