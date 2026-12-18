package com.pizzeria.datos

import com.pizzeria.datos.logica.Despacho
import com.pizzeria.datos.logica.FiltroActividades
import com.pizzeria.datos.logica.FiltroClientes
import com.pizzeria.datos.logica.FiltroPedidos
import com.pizzeria.datos.logica.OrdenClientes
import com.pizzeria.datos.logica.OrdenPedidos
import com.pizzeria.datos.logica.PeriodoActividad
import com.pizzeria.datos.logica.PoliticaAcceso
import com.pizzeria.datos.logica.Precios
import com.pizzeria.datos.logica.Tiempos
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.CategoriaActividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.modelo.Repartidor
import com.pizzeria.datos.modelo.Tamano
import com.pizzeria.datos.modelo.TipoActividad
import com.pizzeria.datos.modelo.TipoPizza
import com.pizzeria.datos.modelo.codigoPedido
import com.pizzeria.datos.modelo.enumSeguro
import com.pizzeria.datos.modelo.idDesdeCodigo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la lógica de negocio: precios, acceso, despacho, filtros y orden. */
class LogicaPizzeriaTest {

    private val juanito = Cliente(1, "Juanito Pérez", "+56 9 1234 5678", "juan.perez@yahoo.com", "Los Aromos 245", registradoEn = 100)
    private val enrique = Cliente(2, "Enrique Fuentealba", "+56 9 8765 4321", "kike@gmail.cl", "Pasaje El Molle 1180", registradoEn = 200)

    private fun pedido(
        id: Long,
        cliente: Cliente,
        estado: EstadoPedido,
        tipo: TipoPizza = TipoPizza.PEPPERONI,
        cantidad: Int = 1,
        entrega: PreferenciaEntrega = PreferenciaEntrega.DOMICILIO,
        creadoEn: Long = id * 1000
    ) = Pedido(
        id = id, clienteId = cliente.id, cliente = cliente, tipo = tipo, tamano = Tamano.MEDIANA,
        extras = emptyList(), cantidad = cantidad, entrega = entrega, direccion = cliente.direccion,
        notas = null, estado = estado, repartidor = null, creadoEn = creadoEn, actualizadoEn = creadoEn, salidaEn = null
    )

    @Test
    fun precioSegunTamanoEIngredientesExtra() {
        assertEquals(8990, Precios.precioUnitario(TipoPizza.PEPPERONI, Tamano.MEDIANA, 0))
        assertEquals(13490, Precios.precioUnitario(TipoPizza.PEPPERONI, Tamano.FAMILIAR, 0)) // 13.485 redondeado
        assertEquals(5390, Precios.precioUnitario(TipoPizza.PEPPERONI, Tamano.PERSONAL, 0))
        assertEquals(10990, Precios.precioUnitario(TipoPizza.PEPPERONI, Tamano.MEDIANA, 2))
    }

    @Test
    fun descuentoConMasDeTresPizzasYCostoDeDespacho() {
        assertEquals(0, Precios.descuento(TipoPizza.MARGARITA, Tamano.MEDIANA, 0, 3))
        assertEquals(3196, Precios.descuento(TipoPizza.MARGARITA, Tamano.MEDIANA, 0, 4)) // 10% de 31.960
        assertEquals(7990 + 1500, Precios.total(TipoPizza.MARGARITA, Tamano.MEDIANA, 0, 1, PreferenciaEntrega.DOMICILIO))
        assertEquals(7990, Precios.total(TipoPizza.MARGARITA, Tamano.MEDIANA, 0, 1, PreferenciaEntrega.RETIRO))
    }

    @Test
    fun tresIntentosFallidosBloqueanLaCuenta() {
        val ahora = 1_000_000L
        assertEquals(1 to 0L, PoliticaAcceso.registrarFallo(0, ahora))
        assertEquals(2 to 0L, PoliticaAcceso.registrarFallo(1, ahora))
        val (intentos, bloqueo) = PoliticaAcceso.registrarFallo(2, ahora)
        assertEquals(0, intentos)
        assertEquals(ahora + PoliticaAcceso.BLOQUEO_MS, bloqueo)
        assertTrue(PoliticaAcceso.estaBloqueado(bloqueo, ahora + 1000))
        assertFalse(PoliticaAcceso.estaBloqueado(bloqueo, bloqueo))
        assertEquals(30L, PoliticaAcceso.segundosRestantes(bloqueo, ahora))
    }

    @Test
    fun seAsignaElRepartidorDisponibleMasCercano() {
        val repartidores = listOf(
            Repartidor(1, "Carlos", "", "Moto", 1.2),
            Repartidor(2, "Valentina", "", "Bicicleta", 0.8, pedidoAsignadoId = 5),
            Repartidor(3, "Matías", "", "Auto", 2.5)
        )
        assertEquals("Carlos", Despacho.elegirRepartidor(repartidores)?.nombre)
        assertNull(Despacho.elegirRepartidor(repartidores.map { it.copy(pedidoAsignadoId = 9) }))
    }

    @Test
    fun progresoDeLaEntregaEnTiempoReal() {
        assertEquals(0f, Despacho.progreso(1000, 1000), 0.001f)
        assertEquals(0.5f, Despacho.progreso(0, Tiempos.ENTREGA_MS / 2), 0.001f)
        assertEquals(1f, Despacho.progreso(0, Tiempos.ENTREGA_MS * 2), 0.001f)
        assertEquals(10L, Despacho.segundosParaLlegar(0, Tiempos.ENTREGA_MS - 10_000))
    }

    @Test
    fun filtroDePedidosPorEstadoEntregaYTexto() {
        val pedidos = listOf(
            pedido(1, juanito, EstadoPedido.EN_PREPARACION),
            pedido(2, enrique, EstadoPedido.LISTO, entrega = PreferenciaEntrega.RETIRO),
            pedido(3, juanito, EstadoPedido.ENTREGADO, tipo = TipoPizza.HAWAIANA)
        )
        assertEquals(listOf(1L), FiltroPedidos(estado = EstadoPedido.EN_PREPARACION).aplicar(pedidos).map { it.id })
        assertEquals(listOf(2L), FiltroPedidos(entrega = PreferenciaEntrega.RETIRO).aplicar(pedidos).map { it.id })
        assertEquals(listOf(3L, 1L), FiltroPedidos(texto = "juanito").aplicar(pedidos).map { it.id })
        assertEquals(listOf(3L), FiltroPedidos(texto = "hawai").aplicar(pedidos).map { it.id })
        assertEquals(listOf(2L), FiltroPedidos(texto = "p-002").aplicar(pedidos).map { it.id })
        assertEquals(1, FiltroPedidos().conteoPorEstado(pedidos)[EstadoPedido.LISTO])
    }

    @Test
    fun ordenDePedidos() {
        val pedidos = listOf(
            pedido(1, juanito, EstadoPedido.LISTO, cantidad = 1),
            pedido(2, enrique, EstadoPedido.LISTO, cantidad = 5),
            pedido(3, juanito, EstadoPedido.LISTO, cantidad = 2)
        )
        assertEquals(listOf(3L, 2L, 1L), FiltroPedidos(orden = OrdenPedidos.MAS_RECIENTES).aplicar(pedidos).map { it.id })
        assertEquals(listOf(1L, 2L, 3L), FiltroPedidos(orden = OrdenPedidos.MAS_ANTIGUOS).aplicar(pedidos).map { it.id })
        assertEquals(2L, FiltroPedidos(orden = OrdenPedidos.MAYOR_TOTAL).aplicar(pedidos).first().id)
        assertEquals(2L, FiltroPedidos(orden = OrdenPedidos.CLIENTE_AZ).aplicar(pedidos).first().id)
    }

    @Test
    fun filtroYOrdenDeClientes() {
        val pedidos = listOf(
            pedido(1, juanito, EstadoPedido.ENTREGADO),
            pedido(2, juanito, EstadoPedido.ENTREGADO),
            pedido(3, enrique, EstadoPedido.EN_CAMINO)
        )
        val clientes = listOf(juanito, enrique)
        assertEquals(listOf("Enrique Fuentealba"), FiltroClientes(texto = "kike").aplicar(clientes, pedidos).map { it.nombre })
        assertEquals(listOf("Juanito Pérez"), FiltroClientes(texto = "1234").aplicar(clientes, pedidos).map { it.nombre })
        assertEquals(listOf("Enrique Fuentealba"), FiltroClientes(soloConPedidosActivos = true).aplicar(clientes, pedidos).map { it.nombre })
        assertEquals("Juanito Pérez", FiltroClientes(orden = OrdenClientes.MAS_PEDIDOS).aplicar(clientes, pedidos).first().nombre)
        assertEquals("Enrique Fuentealba", FiltroClientes(orden = OrdenClientes.MAS_RECIENTES).aplicar(clientes, pedidos).first().nombre)
    }

    @Test
    fun filtroAvanzadoDelHistorial() {
        val ahora = System.currentTimeMillis()
        val actividades = listOf(
            Actividad(1, ahora - 1000, TipoActividad.PEDIDO_CREADO, "Pedido P-004 creado", 4, 1, "Administrador"),
            Actividad(2, ahora - 2000, TipoActividad.SESION_FALLIDA, "Intento fallido", null, null, "Sistema"),
            Actividad(3, ahora - 10L * 24 * 60 * 60 * 1000, TipoActividad.CLIENTE_CREADO, "Cliente antiguo", null, 2, "Administrador")
        )
        assertEquals(listOf(1L), FiltroActividades(categoria = CategoriaActividad.PEDIDOS).aplicar(actividades, ahora).map { it.id })
        assertEquals(listOf(1L, 2L), FiltroActividades(periodo = PeriodoActividad.SEMANA).aplicar(actividades, ahora).map { it.id })
        assertEquals(listOf(1L, 3L), FiltroActividades(texto = "administrador").aplicar(actividades, ahora).map { it.id })
    }

    @Test
    fun codigosDePedidoYValoresSeguros() {
        assertEquals("P-007", codigoPedido(7))
        assertEquals(7L, idDesdeCodigo("p-007"))
        assertEquals(12L, idDesdeCodigo("12"))
        assertNull(idDesdeCodigo("hola"))
        assertEquals(Tamano.MEDIANA, enumSeguro("NO_EXISTE", Tamano.MEDIANA))
        assertEquals(Tamano.FAMILIAR, enumSeguro("FAMILIAR", Tamano.MEDIANA))
    }

    @Test
    fun estadosQuePermitenEditarCancelarYEliminar() {
        assertTrue(EstadoPedido.EN_PREPARACION.puedeEditarse)
        assertFalse(EstadoPedido.LISTO.puedeEditarse)
        assertTrue(EstadoPedido.LISTO.puedeCancelarse)
        assertFalse(EstadoPedido.EN_CAMINO.puedeEliminarse)
        assertTrue(EstadoPedido.ENTREGADO.puedeEliminarse)
    }

    @Test
    fun descripcionYTextoParaCompartir() {
        val p = pedido(4, juanito, EstadoPedido.LISTO, cantidad = 2).copy(extras = listOf("Tocino"))
        assertEquals("2 x Pepperoni Mediana + Tocino", p.descripcion())
        assertTrue(p.ingredientes().contains("tocino"))
        assertTrue(p.textoParaCompartir().contains("Total: \$21.480"))
    }
}
