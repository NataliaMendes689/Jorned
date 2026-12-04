package subsistema2.cep;

/** Subsistema de CEP simulado (também é um Singleton eager). */
public class CepApi {

	private static CepApi instancia = new CepApi();

	private CepApi() {
		super();
	}

	public static CepApi getInstancia() {
		return instancia;
	}

	public String recuperarCidade(String cep) {
		return "Araraquara";
	}

	public String recuperarEstado(String cep) {
		return "SP";
	}
}
