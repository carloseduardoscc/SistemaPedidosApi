package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.comand.AtualizarItemCommand;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.item.ItemDetalhadoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.NaoEncontradoException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.ItemPedidoMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.ItemPedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.projections.ItemPedidoDetalhadoProjection;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.ItemPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Pedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Produto;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.StatusPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemPedidoServiceTest {

    @InjectMocks
    ItemPedidoService itemPedidoService;
    @Mock
    ItemPedidoRepository repository;
    @Mock
    ItemPedidoMapper mapper;

    UUID itemId;
    UUID pedidoId;
    UUID produtoId;
    Pedido pedido;
    Produto produto;
    ItemPedido itemPedido;
    ItemDetalhadoDTO itemDetalhadoDTOExpected;

    @BeforeEach
    void setup() {
        itemId = UUID.randomUUID();
        pedidoId = UUID.randomUUID();
        produtoId = UUID.randomUUID();

        pedido = new Pedido();
        pedido.setId(pedidoId);
        pedido.setStatus(StatusPedido.PENDENTE);

        produto = new Produto();
        produto.setId(produtoId);
        produto.setNome("Produto teste");
        produto.setPrecoUnitario(new BigDecimal("100.00"));

        itemPedido = new ItemPedido(2, produto, pedido);
        itemPedido.setId(itemId);

        itemDetalhadoDTOExpected = new ItemDetalhadoDTO(
                itemId,
                pedidoId,
                "Produto teste",
                2,
                new BigDecimal("100.00")
        );
    }

    @Test
    @DisplayName("Deve buscar detalhes do item")
    void deveBuscarDetalhesDoItem() {
        // Preparando cenário
        ItemPedidoDetalhadoProjection projection = mock(ItemPedidoDetalhadoProjection.class);

        when(repository.buscarItemPedidoDetalhadoProjection(itemId)).thenReturn(Optional.of(projection));
        when(mapper.fromProjectionToDTO(projection)).thenReturn(itemDetalhadoDTOExpected);

        // Execução
        ItemDetalhadoDTO itemDetalhadoDTO = itemPedidoService.buscarDetalhes(itemId);

        // Verificação
        assertThat(itemDetalhadoDTO).isEqualTo(itemDetalhadoDTOExpected);
        verify(repository).buscarItemPedidoDetalhadoProjection(itemId);
        verify(mapper).fromProjectionToDTO(projection);
    }

    @Test
    @DisplayName("Deve lançar erro ao buscar detalhes de item inexistente")
    void deveLancarErroAoBuscarDetalhesDeItemInexistente() {
        // Preparando cenário
        when(repository.buscarItemPedidoDetalhadoProjection(itemId)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> itemPedidoService.buscarDetalhes(itemId));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve remover item")
    void deveRemoverItem() {
        // Preparando cenário
        when(repository.existsById(any())).thenReturn(true);
        when(repository.deleteByIdIfPedidoPendente(itemId)).thenReturn(1);

        // Execução
        itemPedidoService.remover(itemId);

        // Verificação
        verify(repository).existsById(itemId);
        verify(repository).deleteByIdIfPedidoPendente(itemId);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar remover item inexistente")
    void deveLancarErroAoTentarRemoverItemInexistente() {
        // Preparando cenário
        when(repository.existsById(itemId)).thenReturn(false);

        // Execução
        var erro = catchThrowable(() -> itemPedidoService.remover(itemId));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(repository, never()).deleteByIdIfPedidoPendente(any());
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar remover item de pedido não pendente")
    void deveLancarErroAoTentarRemoverItemDePedidoNaoPendente() {
        // Preparando cenário
        when(repository.existsById(itemId)).thenReturn(true);
        when(repository.deleteByIdIfPedidoPendente(itemId)).thenReturn(0);

        // Execução
        var erro = catchThrowable(() -> itemPedidoService.remover(itemId));

        // Verificação
        assertThat(erro).isInstanceOf(RegraDeNegocioException.class);
        verify(repository).existsById(itemId);
        verify(repository).deleteByIdIfPedidoPendente(itemId);
    }

    @Test
    @DisplayName("Deve atualizar quantidade do item")
    void deveAtualizarQuantidadeDoItem() {
        // Preparando cenário
        AtualizarItemCommand dados = new AtualizarItemCommand(5);

        when(repository.buscarItemFetchPedido(itemId)).thenReturn(Optional.of(itemPedido));

        // Execução
        itemPedidoService.atualizar(dados, itemId);

        // Verificação
        assertThat(itemPedido.getQuantidade()).isEqualTo(5);
        verify(repository).buscarItemFetchPedido(itemId);
    }

    @Test
    @DisplayName("Deve diminuir quantidade do item")
    void deveDiminuirQuantidadeDoItem() {
        // Preparando cenário
        AtualizarItemCommand dados = new AtualizarItemCommand(1);

        when(repository.buscarItemFetchPedido(itemId)).thenReturn(Optional.of(itemPedido));

        // Execução
        itemPedidoService.atualizar(dados, itemId);

        // Verificação
        assertThat(itemPedido.getQuantidade()).isEqualTo(1);
        verify(repository).buscarItemFetchPedido(itemId);
    }

    @Test
    @DisplayName("Não deve alterar item quando quantidade for nula")
    void naoDeveAlterarItemQuandoQuantidadeForNula() {
        // Preparando cenário
        AtualizarItemCommand dados = new AtualizarItemCommand(null);

        when(repository.buscarItemFetchPedido(itemId)).thenReturn(Optional.of(itemPedido));

        // Execução
        itemPedidoService.atualizar(dados, itemId);

        // Verificação
        assertThat(itemPedido.getQuantidade()).isEqualTo(2);
        verify(repository).buscarItemFetchPedido(itemId);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar atualizar item inexistente")
    void deveLancarErroAoTentarAtualizarItemInexistente() {
        // Preparando cenário
        AtualizarItemCommand dados = new AtualizarItemCommand(5);

        when(repository.buscarItemFetchPedido(itemId)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> itemPedidoService.atualizar(dados, itemId));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar atualizar item com quantidade inválida")
    void deveLancarErroAoTentarAtualizarItemComQuantidadeInvalida() {
        // Preparando cenário
        AtualizarItemCommand dados = new AtualizarItemCommand(0);

        when(repository.buscarItemFetchPedido(itemId)).thenReturn(Optional.of(itemPedido));

        // Execução
        var erro = catchThrowable(() -> itemPedidoService.atualizar(dados, itemId));

        // Verificação
        assertThat(erro).isInstanceOf(RegraDeNegocioException.class);
    }
}