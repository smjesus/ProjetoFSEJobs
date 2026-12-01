/**
 * Projeto:  FSE Jobs  -  Organizador de Trabalhos no FSE
 * 
 * Gerente:  Sergio Murilo  -  smurilo at GMail
 * Data:     Balneario Camboriu/SC  -  2025
 * Equipe:   Murilo, Victor
 */
package br.com.aeroceti.fsejobs.dto;

/**
 * DTO para apresentar o resumo de uma Rota.
 *
 * @author Sergio Murilo - smurilo at Gmail.com
 * @version 1.0
 */
public class ResumoRotaDTO {

    private String origem;
    private String destino;
    private int totalPAX;
    private double totalPay;

    public String getOrigem() {
        return origem;
    }

    public void setOrigem(String origem) {
        this.origem = origem;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public int getTotalPAX() {
        return totalPAX;
    }

    public void setTotalPAX(int totalPAX) {
        this.totalPAX = totalPAX;
    }

    public double getTotalPay() {
        return totalPay;
    }

    public void setTotalPay(double totalPay) {
        this.totalPay = totalPay;
    }

}
/*                    End of Class                                            */