# PizzeriaApp: Evaluación Final Transversal (PMY2201)

Aplicación Android en Kotlin, Jetpack Compose y Material 3 para gestionar una pizzería: pedidos,
clientes, repartidores, promociones y un portal para que los clientes sigan sus pedidos.
Los datos se guardan en una base de datos local **Room**, así que se conservan al cerrar la app.
## Requisitos de la evaluación y dónde están en el código

### Componentes Android
- **Service** en primer plano: seguimiento del reparto.
- **Content Provider** de solo lectura (`content://com.pizzeria.app.provider/pedidos`), protegido con el permiso `LEER_PEDIDOS`.
- **Broadcast Receiver**: cambios de Wi-Fi y modo avión.
- **Intent Filter**: el enlace `pizzeria://pedido/P-003` abre el detalle del pedido (exige sesión).

## Arquitectura
Patrón **MVVM + Repository** en tres módulos Gradle:

```
PizzeriaApp/
├── app/          Activities, pantallas Compose, ViewModels y componentes Android
│   └── com/pizzeria/app/
│       ├── sesion/        Sesión y control de acceso por rol
│       ├── navegacion/    Intents explícitos e implícitos
│       ├── componentes/   Service, Provider, Receiver, notificaciones y vigilante
│       └── ui/            acceso, inicio, pedidos, clientes, repartidores,
│                          historial, promociones, portal, componentes, theme
├── datos/        Modelo, reglas de negocio, base de datos Room y repositorio
│   └── com/pizzeria/datos/
│       ├── modelo/        Pedido, Cliente, Repartidor, Promocion, Actividad...
│       ├── logica/        Precios, Reglas (acceso, tiempos, despacho) y Filtros
│       ├── local/         Tablas, DAOs y PizzeriaDatabase
│       └── repositorio/   RepositorioPizzeria y Resultado
└── utilidades/   Validaciones, Seguridad (cifrado de contraseñas) y Formato
```

**Flujo:** la pantalla (Compose) observa el `StateFlow` del ViewModel. El ViewModel llama al
repositorio, que valida, escribe en Room y registra la actividad. Room emite los cambios y todas
las pantallas se actualizan solas.

## Reglas de negocio
- **Precio**: precio base × tamaño (Personal ×0,6, Mediana ×1, Familiar ×1,5) + $1.000 por ingrediente extra (máximo 5).
- **Descuento**: 10 % si se piden más de 3 pizzas. **Despacho**: $1.500 a domicilio, gratis al retirar.
- **Edición**: solo mientras el pedido está en preparación. **Eliminación**: no se puede mientras va en camino.
- **Clientes**: no se pueden eliminar si tienen pedidos activos.
- **Entrega simulada**: 30 s desde que sale el repartidor.
