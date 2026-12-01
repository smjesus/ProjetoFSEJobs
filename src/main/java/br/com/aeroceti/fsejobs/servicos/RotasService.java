/**
 * Projeto:  Fleet Care Amazon  -  Sistema de Controle de Locacao e Manutencao de Veiculos.
 * Gerente:  Sergio Murilo  -  smurilo at GMail
 * Data:     Manaus/AM  -  2023
 * Equipe:   Murilo, Victor
 */
package br.com.aeroceti.fsejobs.servicos;

import java.util.List;
import org.slf4j.Logger;
import java.util.Optional;
import java.util.ArrayList;
import org.slf4j.LoggerFactory;
import jakarta.xml.bind.JAXBException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import br.com.aeroceti.fsejobs.componentes.UsuarioAutenticado;
import br.com.aeroceti.fsejobs.dto.AirportDbResponse;
import br.com.aeroceti.fsejobs.entidades.fse.assigments.AssignmentItems;
import br.com.aeroceti.fsejobs.entidades.fse.IcaoJobsTo;
import br.com.aeroceti.fsejobs.entidades.user.RotasDeTrabalho;
import br.com.aeroceti.fsejobs.entidades.user.Usuario;
import br.com.aeroceti.fsejobs.entidades.user.UsuarioLogin;
import br.com.aeroceti.fsejobs.repositorios.RotasDeTrabalhoRepository;
import br.com.aeroceti.fsejobs.repositorios.UsuarioRepository;
import jakarta.transaction.Transactional;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.client.RestClient;

/**
 * Classe de SERVICOS para o objeto RotasDeServico.
 *
 * @author Sergio Murilo - smurilo at Gmail.com
 * @version 1.0
 */
@Service
public class RotasService {
    
    @Autowired
    private RotasDeTrabalhoRepository rotasRepository;
    @Autowired
    private XmlParserService xmlParserService; 
    @Autowired
    private UsuarioRepository userRepository;
    
    @Value("${application.show.parsexml}")
    private boolean showMatchXmlResults;
    
    
    private final RestClient restClient = RestClient.create();
    
    @Value("${airportdb.api.url}")
    private String apiUrl;
    @Value("${airportdb.api.token}")
    private String apiToken;
    
    private final double RAIO_TERRA_NM = 3440.065;
    private final Logger logger = LoggerFactory.getLogger(RotasDeTrabalhoRepository.class);

    /**
     * Listagem de TODAS as ROTAS cadastradas no Banco de dados.
     *
     * @return ArrayList com varios objetos RotasDeTrabalho
     */
    public List<RotasDeTrabalho> listar() {
        UsuarioLogin usuario = UsuarioAutenticado.get();
        logger.info("Executado Servico de listagem das rotas do usuario (Nivel: {}) ...", usuario.getUsuario().getNivelAcesso().getNome());
        if (usuario == null) {
            return new ArrayList<>();
        }
        boolean admin = "Administrador".equalsIgnoreCase( usuario.getUsuario().getNivelAcesso().getNome().trim() ) ;
        if( admin) return rotasRepository.findAll();
        
        return rotasRepository.findByUsuarioEntidadeID(usuario.getId());
    }

    /**
     * Listagem PAGINADA de todos as ROTAS cadastradas no Banco de dados.
     * 
     * @param page     - pagina atual da requisicao
     * @param pageSize - tamanho de itens para apresentar na pagina
     * @return         - devolve pra View um objeto Pageable
     */
    public Page<RotasDeTrabalho> paginar(int page, int pageSize){
        Pageable pageable;
        UsuarioLogin usuario = UsuarioAutenticado.get();
        logger.info("Executado Servico de listagem PAGINADA das ROTAS do usuario (Nivel: {}) ...", usuario.getUsuario().getNivelAcesso().getNome());

        boolean admin = "Administrador".equalsIgnoreCase( usuario.getUsuario().getNivelAcesso().getNome() );

        if (admin) {
            pageable = PageRequest.of((page -1), pageSize, Sort.by("usuario.nome").ascending());
            return rotasRepository.findAll(pageable);
        }

        // usuário comum → sem ordenação
        pageable = PageRequest.of((page -1), pageSize);
        return rotasRepository.findByUsuarioEntidadeID(usuario.getId(), pageable);
    }
    
    /**
     * Busca uma ROTA pelo ID cadastrada no Banco de dados.
     *
     * @param  identidade - ID do objeto desejado do banco de dados
     * @return OPTIONAL   - Objeto Optional contendo a ROTA encontrada (se houver)
     */
    public Optional<RotasDeTrabalho> buscarRota(Long identidade) {
        return rotasRepository.findByEntidadeID(identidade);
    }
            
    /**
     * Metodo para atualizar uma ROTA do Usuario na base de dados.
     *
     * @param rota - Objeto RotasDeTrabalho com os dados a serem gravados
     * @return ResponseEntity contendo uma mensagem de erro OU um objeto Usuario cadastrado
     */
    public ResponseEntity<?> atualizarRota(RotasDeTrabalho rota) {
        logger.info("Persistindo a Rota do usuario (" + rota.getUsuario().getNome() + ") no banco de dados...");
        if ("000".equals(rota.getDistancia())) {
            String distanciaCalculada = obterDistanciaEntreAeroportos(rota.getOrigem(), rota.getDestino());
            rota.setDistancia(distanciaCalculada);
        }
        rotasRepository.save(rota);
        return new ResponseEntity<>("Preferencia Salva no Banco de Dados!", HttpStatus.OK);
    }    
    
    @Transactional
    @Async("taskFSEExecutor")
    public void sincronizarRota(Long userID) {
        logger.info("SINCRONIZAÇÃO de Dados das Rotas iniciada! {}", Thread.currentThread().getName());
        Optional<Usuario> usuarioSolicitado = userRepository.findByEntidadeID(userID);
        if( usuarioSolicitado.isPresent() ) {
            Usuario usuario = usuarioSolicitado.get();
            List<RotasDeTrabalho> listaRotas = new ArrayList<>(usuario.getRotas());
            for (int i = 0; i < listaRotas.size(); i += 5) {
                int fim = Math.min(i + 5, listaRotas.size());

                for (int j = i; j < fim; j++) {
                    processarDataFeedRotas(listaRotas.get(j), usuario.getPreferencias().getApiKey().trim());
                }

                if (fim < listaRotas.size()) {
                    try {
                        logger.info("Limite de Requisições atingido!! Aguardando 60 segundos ...");
                        TimeUnit.SECONDS.sleep(70);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        logger.info("SINCRONIZAÇÃO Cancelada: {}", e.getMessage());
                    }
                }
            } 
            logger.info("Sincronização de Rotas concluída!");
        } else {
            logger.info("SINCRONIZAÇÃO NÃO REALIZADA - Referencia Invalida! ");
        }  
    }
    
    private void processarDataFeedRotas(RotasDeTrabalho rota, String apiKEY) {
        logger.info("Sincronizando a Rota do usuario ({} - {})...", rota.getOrigem(), rota.getDestino());
        if( showMatchXmlResults) logger.info("API KEY: {}", apiKEY);
        try{
            // Chama o serviço do FSEconomy e sumariza a disponibilidade da rota:
            IcaoJobsTo jobs = xmlParserService.parseXmlIcaoTo(rota.getDestino(), apiKEY.trim());
            rota.setTotalItensJobsTo(0); rota.setValorTotalJobsTo(0.0);
            rota.setTotalCargaJobsTo(0); rota.setQuantidadeCarga(0);
            jobs.getAssignments().stream().forEach( trabalho -> {
                if( trabalho.getFromIcao().trim().equalsIgnoreCase(rota.getOrigem()) && 
                    trabalho.getToIcao().trim()  .equalsIgnoreCase(rota.getDestino())        ) {
                    if( showMatchXmlResults) {
                        System.out.println("----------------------------------------------");
                        System.out.println("FROM ...: " + trabalho.getFromIcao());
                        System.out.println("TO .....: " + trabalho.getToIcao());
                        System.out.println("VALOR ..: " + trabalho.getPay());
                        System.out.println("VALOR ..: " + trabalho.getAmount());
                        System.out.println("VALOR ..: " + trabalho.getCommodity());
                        System.out.println("----------------------------------------------");
                    }
                    if( trabalho.getUnitType().equalsIgnoreCase("passengers") ) {
                        rota.setTotalItensJobsTo(rota.getTotalItensJobsTo()+trabalho.getAmount());
                        rota.setValorTotalJobsTo(rota.getValorTotalJobsTo()+trabalho.getPay());
                    }
                    if( trabalho.getUnitType().equalsIgnoreCase("kg") ) {
                        rota.setQuantidadeCarga( rota.getQuantidadeCarga() + trabalho.getAmount() );
                        rota.setTotalCargaJobsTo( rota.getTotalCargaJobsTo() + 1 );
                    }
                }
            });
            logger.info("Verificando JOBS já SELECIONADOS na rota ({} - {})...", rota.getOrigem(), rota.getDestino());
            // Chama novamente o serviço do FSEconomy e sumariza os Assignments do usuaio:
            AssignmentItems myJobs = xmlParserService.parseXmlAssigned(apiKEY.trim());
            rota.setTotalItensAssings(0); rota.setValorTotalAssings(0.0);
            rota.setTotalCargaAssings(0); rota.setQuantidadeCargaAssings(0);
            myJobs.getAssignments().stream().forEach( trabalho -> {
                if( trabalho.getFrom().trim().equalsIgnoreCase(rota.getOrigem()) && 
                    trabalho.getDestination().trim()  .equalsIgnoreCase(rota.getDestino())        ) {
                    if( showMatchXmlResults) {
                        System.out.println("----------------------------------------------");
                        System.out.println("FROM ...: " + trabalho.getFrom());
                        System.out.println("TO .....: " + trabalho.getDestination());
                        System.out.println("VALOR ..: " + trabalho.getPay());
                        System.out.println("VALOR ..: " + trabalho.getAmount());
                        System.out.println("VALOR ..: " + trabalho.getAssignment());
                        System.out.println("----------------------------------------------");
                    }
                    if( trabalho.getUnits().equalsIgnoreCase("passengers") ) {
                        rota.setTotalItensAssings(rota.getTotalItensAssings()+trabalho.getAmount());
                        rota.setValorTotalAssings(rota.getValorTotalAssings()+trabalho.getPay());
                    }
                    if( trabalho.getUnits().equalsIgnoreCase("kg") ) {
                        rota.setTotalCargaAssings( rota.getTotalCargaAssings() + 1 );
                        rota.setQuantidadeCargaAssings( rota.getQuantidadeCargaAssings() + trabalho.getAmount() );
                    }
                }
            });
            rotasRepository.save(rota);    
        } catch (JAXBException e) {
            logger.info("FALHA na SINCRONIZACAO: JAXB error: {} - {}", e.getMessage(), e.getErrorCode());
        }    
    }
    
    /**
     * DELETA uma permissao do banco de dados.
     *
     * @param rota - Rota a ser deletada
     * @return ResponseEntity - Mensagem de Erro ou Sucesso na operacao
     */
    public ResponseEntity<?> removerRota(RotasDeTrabalho rota) {
        rota.setUsuario(null);
        rotasRepository.delete(rota);
        logger.info("Servico executado: Rota DELETADA no Sistema!");
        return ResponseEntity.status(HttpStatus.OK)
                .body(ProblemDetail.forStatusAndDetail(
                        HttpStatus.OK,
                        "Rota DELETADA no Sistema!"
        ));
    }

    //  METODOS INTERNOS DO CONTROLLER
    
    private String obterDistanciaEntreAeroportos(String icaoOrigem, String icaoDestino) {
        if (icaoOrigem == null || icaoDestino == null || icaoOrigem.isBlank() || icaoDestino.isBlank()) {
            logger.info("ERRO de Processamento: Não recebeu dados válidos (TO/FROM).");
            return "000";
        }
        logger.info("Buscando a distancia entre {} e {} ...", icaoOrigem, icaoDestino);

        try {
            AirportDbResponse origem = buscarAeroporto(icaoOrigem.trim().toUpperCase());
            AirportDbResponse destino = buscarAeroporto(icaoDestino.trim().toUpperCase());

            if (origem == null || destino == null ||
                origem.latitudeDeg() == null || origem.longitudeDeg() == null ||
                destino.latitudeDeg() == null || destino.longitudeDeg() == null) {
                logger.info("ERRO de Processamento: Não recebeu dados válidos (LAT/LONG).");
                return "000";
            }

            double distanciaNm = calcularHaversineNm(
                    origem.latitudeDeg(), origem.longitudeDeg(),
                    destino.latitudeDeg(), destino.longitudeDeg()
            );

            // Arredonda para o inteiro mais próximo e formata com no mínimo 3 dígitos (ex: 86 -> "086", 1250 -> "1250")
            long distanciaArredondada = Math.round(distanciaNm);
            return String.format("%03d", distanciaArredondada);

        } catch (Exception e) {
            logger.error("Erro ao calcular distância entre {} e {}: {}", icaoOrigem, icaoDestino, e.getMessage());
            return "000";
        }
    }

    private AirportDbResponse buscarAeroporto(String icao) {
        logger.info("Obtendo a Lat/Long de {} ...", icao);
        return restClient.get()
                .uri(apiUrl + "{icao}?apiToken={token}", icao, apiToken)
                .header("Connection", "close")
                .retrieve()
                .body(AirportDbResponse.class);
    }

    private double calcularHaversineNm(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2)
                * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return RAIO_TERRA_NM * c;
    }
    
    
}
/*                    End of Class                                            */