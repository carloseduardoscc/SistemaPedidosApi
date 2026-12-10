package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.comand.AdicionarItemPedidoCommand;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.pedido.ItemAdicionadoResponseDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.pedido.PedidoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.pedido.PedidoDetalhadoDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.NaoEncontradoException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.ItemPedidoMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.PedidoMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.query_filters.RequisicaoFiltroPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.strategies.fluxo_pedidos.TornarCanceladoStrategy;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.strategies.fluxo_pedidos.TornarEntregueStrategy;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.strategies.fluxo_pedidos.TornarEnviadoStrategy;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.strategies.fluxo_pedidos.TornarPagoStrategy;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.ItemPedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.PedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.ProdutoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.ItemPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Pedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Produto;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.StatusPedido;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @InjectMocks
    PedidoService pedidoService;
    @Mock
    PedidoRepository pedidoRepository;
    @Mock
    ItemPedidoRepository itemPedidoRepository;
    @Mock
    ProdutoRepository produtoRepository;
    @Mock
    ItemPedidoMapper itemPedidoMapper;
    @Mock
    PedidoMapper pedidoMapper;
    @Mock
    TornarPagoStrategy tornarPagoStrategy;
    @Mock
    TornarEnviadoStrategy tornarEnviadoStrategy;
    @Mock
    TornarEntregueStrategy tornarEntregueStrategy;
    @Mock
    TornarCanceladoStrategy tornarCanceladoStrategy;

    UUID pedidoId;
    UUID produtoId;
    UUID itemId;
    Pedido pedido;
    Produto produto;
    PedidoDetalhadoDTO pedidoDetalhadoDTOExpected;

    @BeforeEach
    void setup() {
        pedidoId = UUID.randomUUID();
        produtoId = UUID.randomUUID();
        itemId = UUID.randomUUID();

        pedido = new Pedido();
        pedido.setId(pedidoId);
        pedido.setDataHoraPedido(LocalDateTime.now().minusDays(1));
        pedido.setStatus(StatusPedido.PENDENTE);

        produto = new Produto();
        produto.setId(produtoId);
        produto.setNome("Produto teste");
        produto.setPrecoUnitario(new BigDecimal("100.00"));

        pedidoDetalhadoDTOExpected = new PedidoDetalhadoDTO(
                pedidoId,
                pedido.getDataHoraPedido(),
                StatusPedido.PENDENTE,
                List.of(),
                0,
                BigDecimal.ZERO,
                null,
                java.util.Set.of(),
                null
        );
    }

    @Test
    @DisplayName("Deve obter detalhes do pedido")
    void deveObterDetalhesDoPedido() {
        // Preparando cenário
        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.of(pedido));
        when(pedidoMapper.toDTODetalhado(pedido)).thenReturn(pedidoDetalhadoDTOExpected);

        // Execução
        PedidoDetalhadoDTO pedidoDetalhadoDTO = pedidoService.obterDetalhes(pedidoId);

        // Verificação
        assertThat(pedidoDetalhadoDTO).isEqualTo(pedidoDetalhadoDTOExpected);
        verify(pedidoRepository).buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId);
        verify(pedidoMapper).toDTODetalhado(pedido);
    }

    @Test
    @DisplayName("Deve lançar erro ao obter detalhes de pedido inexistente")
    void deveLancarErroAoObterDetalhesDePedidoInexistente() {
        // Preparando cenário
        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> pedidoService.obterDetalhes(pedidoId));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve pesquisar listagem de pedidos")
    void devePesquisarListagemDePedidos() {
        // Preparando cenário
        Pedido pedido1 = new Pedido();
        pedido1.setId(UUID.randomUUID());
        pedido1.setStatus(StatusPedido.PENDENTE);

        Pedido pedido2 = new Pedido();
        pedido2.setId(UUID.randomUUID());
        pedido2.setStatus(StatusPedido.PAGO);

        PedidoDTO pedidoDTO1 = new PedidoDTO(
                pedido1.getId(),
                LocalDateTime.now().minusDays(2),
                StatusPedido.PENDENTE,
                List.of(),
                "Cliente teste 1"
        );
        PedidoDTO pedidoDTO2 = new PedidoDTO(
                pedido2.getId(),
                LocalDateTime.now().minusDays(1),
                StatusPedido.PAGO,
                List.of(),
                "Cliente teste 2"
        );

        List<Pedido> pedidos = List.of(pedido1, pedido2);
        PageRequest pageRequest = PageRequest.of(0, 10);
        Page<Pedido> expectedPageReturn = new PageImpl<>(
                pedidos,
                pageRequest,
                pedidos.size()
        );
        RequisicaoFiltroPedido parametros = mock(RequisicaoFiltroPedido.class);

        when(parametros.toSpecification()).thenReturn(mock(Specification.class));
        when(pedidoRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(expectedPageReturn);
        when(pedidoMapper.toDTO(pedido1)).thenReturn(pedidoDTO1);
        when(pedidoMapper.toDTO(pedido2)).thenReturn(pedidoDTO2);

        // Execução
        Page<PedidoDTO> pagina = pedidoService.pesquisarListagem(pageRequest, parametros);

        // Verificação
        assertThat(pagina.getContent()).containsExactly(pedidoDTO1, pedidoDTO2);
        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getNumber()).isZero();
        assertThat(pagina.getSize()).isEqualTo(10);
        verify(pedidoRepository).findAll(any(Specification.class), any(PageRequest.class));
        verify(pedidoMapper).toDTO(pedido1);
        verify(pedidoMapper).toDTO(pedido2);
    }

    @Test
    @DisplayName("Deve adicionar novo item ao pedido")
    void deveAdicionarNovoItemAoPedido() {
        // Preparando cenário
        AdicionarItemPedidoCommand dadosNovoItem = new AdicionarItemPedidoCommand(produtoId, 2);
        ItemAdicionadoResponseDTO expectedResponse = new ItemAdicionadoResponseDTO(pedidoId, itemId);

        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.of(pedido));
        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));
        when(itemPedidoRepository.save(any(ItemPedido.class))).thenAnswer(invocation -> {
            ItemPedido itemPedido = invocation.getArgument(0);
            itemPedido.setId(itemId);
            return itemPedido;
        });
        when(itemPedidoMapper.toPedidoAdicionadoResponseDTO(any(ItemPedido.class))).thenReturn(expectedResponse);

        // Execução
        ItemAdicionadoResponseDTO response = pedidoService.adicionarItem(pedidoId, dadosNovoItem);

        // Verificação
        assertThat(response).isEqualTo(expectedResponse);
        assertThat(pedido.getItens()).hasSize(1);
        verify(pedidoRepository).buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId);
        verify(produtoRepository).findById(produtoId);
        verify(itemPedidoRepository).save(any(ItemPedido.class));
        verify(itemPedidoMapper).toPedidoAdicionadoResponseDTO(any(ItemPedido.class));
    }

    @Test
    @DisplayName("Deve acrescentar quantidade quando item com mesmo produto já existe no pedido")
    void deveAcrescentarQuantidadeQuandoItemComMesmoProdutoJaExisteNoPedido() {
        // Preparando cenário
        ItemPedido itemExistente = new ItemPedido(2, produto, pedido);
        itemExistente.setId(itemId);
        pedido.adicionarItem(itemExistente);

        AdicionarItemPedidoCommand dadosNovoItem = new AdicionarItemPedidoCommand(produtoId, 3);
        ItemAdicionadoResponseDTO expectedResponse = new ItemAdicionadoResponseDTO(pedidoId, itemId);

        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.of(pedido));
        when(produtoRepository.findById(produtoId)).thenReturn(Optional.of(produto));
        when(itemPedidoRepository.save(itemExistente)).thenReturn(itemExistente);
        when(itemPedidoMapper.toPedidoAdicionadoResponseDTO(itemExistente)).thenReturn(expectedResponse);

        // Execução
        ItemAdicionadoResponseDTO response = pedidoService.adicionarItem(pedidoId, dadosNovoItem);

        // Verificação
        assertThat(response).isEqualTo(expectedResponse);
        assertThat(itemExistente.getQuantidade()).isEqualTo(5);
        assertThat(pedido.getItens()).hasSize(1);
        verify(itemPedidoRepository).save(itemExistente);
        verify(itemPedidoMapper).toPedidoAdicionadoResponseDTO(itemExistente);
    }

    @Test
    @DisplayName("Deve lançar erro ao adicionar item em pedido inexistente")
    void deveLancarErroAoAdicionarItemEmPedidoInexistente() {
        // Preparando cenário
        AdicionarItemPedidoCommand dadosNovoItem = new AdicionarItemPedidoCommand(produtoId, 2);

        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> pedidoService.adicionarItem(pedidoId, dadosNovoItem));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(produtoRepository, never()).findById(any());
        verify(itemPedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve lançar erro ao adicionar produto inexistente ao pedido")
    void deveLancarErroAoAdicionarProdutoInexistenteAoPedido() {
        // Preparando cenário
        AdicionarItemPedidoCommand dadosNovoItem = new AdicionarItemPedidoCommand(produtoId, 2);

        when(pedidoRepository.buscarPedidoFetchProdutoItemAtualizacaostatus(pedidoId)).thenReturn(Optional.of(pedido));
        when(produtoRepository.findById(produtoId)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> pedidoService.adicionarItem(pedidoId, dadosNovoItem));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
        verify(itemPedidoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve tornar pedido pago")
    void deveTornarPedidoPago() {
        // Execução
        pedidoService.tornarPago(pedidoId);

        // Verificação
        verify(tornarPagoStrategy).executar(pedidoId);
    }

    @Test
    @DisplayName("Deve tornar pedido enviado")
    void deveTornarPedidoEnviado() {
        // Execução
        pedidoService.tornarEnviado(pedidoId);

        // Verificação
        verify(tornarEnviadoStrategy).executar(pedidoId);
    }

    @Test
    @DisplayName("Deve tornar pedido entregue")
    void deveTornarPedidoEntregue() {
        // Execução
        pedidoService.tornarEntregue(pedidoId);

        // Verificação
        verify(tornarEntregueStrategy).executar(pedidoId);
    }

    @Test
    @DisplayName("Deve tornar pedido cancelado")
    void deveTornarPedidoCancelado() {
        // Execução
        pedidoService.tornarCancelado(pedidoId);

        // Verificação
        verify(tornarCanceladoStrategy).executar(pedidoId);
    }
}