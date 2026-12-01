/**
 * Projeto:  FSE Jobs  -  Organizador de Trabalhos no FSE
 * 
 * Gerente:  Sergio Murilo  -  smurilo at GMail
 * Data:     Belo Horizonte/MG  -  2026
 * Equipe:   Murilo, Victor
 */
package br.com.aeroceti.fsejobs.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * REGISTRO para obter os dados de um aeroporto.
 *
 * @author Sergio Murilo - smurilo at Gmail.com
 * @version 1.0
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AirportDbResponse(
    @JsonProperty("latitude_deg") Double latitudeDeg,
    @JsonProperty("longitude_deg") Double longitudeDeg
) {}

/*                    End of Class                                            */