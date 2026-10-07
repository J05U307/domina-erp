# Diagrama general de casos de uso

## ERP -- Domina Café de Especialidad

### Actores del sistema

-   **Administrador**
-   **Personal de atención / Cajero**
-   **Encargado de compras**
-   **Encargado de almacén**

### Casos de uso

  -----------------------------------------------------------------------
  Código                  Caso de uso             Actor principal
  ----------------------- ----------------------- -----------------------
  CU-01                   Iniciar sesión          Todos

  CU-02                   Gestionar usuarios      Administrador

  CU-03                   Gestionar productos     Administrador

  CU-04                   Gestionar insumos       Administrador

  CU-05                   Gestionar recetas       Administrador

  CU-06                   Registrar venta         Personal de atención /
                                                  Cajero

  CU-07                   Registrar pago          Personal de atención /
                                                  Cajero

  CU-08                   Consultar ventas        Administrador /
                                                  Personal de atención /
                                                  Cajero

  CU-09                   Abrir caja              Personal de atención /
                                                  Cajero

  CU-10                   Cerrar caja             Personal de atención /
                                                  Cajero

  CU-11                   Gestionar proveedores   Administrador /
                                                  Encargado de compras

  CU-12                   Registrar compra        Encargado de compras

  CU-13                   Consultar inventario    Encargado de almacén /
                                                  Administrador

  CU-14                   Registrar merma         Encargado de almacén

  CU-15                   Registrar ajuste de     Encargado de almacén
                          inventario              

  CU-16                   Gestionar clientes      Administrador /
                                                  Personal de atención /
                                                  Cajero

  CU-17                   Consultar reporte de    Administrador
                          ventas                  

  CU-18                   Consultar reporte de    Administrador
                          inventario              
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## Diagrama Mermaid

``` mermaid
flowchart LR

    %% ACTORES
    ADM["👤 Administrador"]
    CAJ["👤 Personal de atención / Cajero"]
    COM["👤 Encargado de compras"]
    ALM["👤 Encargado de almacén"]

    %% SISTEMA
    subgraph ERP["ERP - Domina Café de Especialidad"]

        subgraph SEG["Seguridad"]
            CU01(["CU-01<br/>Iniciar sesión"])
            CU02(["CU-02<br/>Gestionar usuarios"])
        end

        subgraph PROD["Productos y recetas"]
            CU03(["CU-03<br/>Gestionar productos"])
            CU04(["CU-04<br/>Gestionar insumos"])
            CU05(["CU-05<br/>Gestionar recetas"])
        end

        subgraph VEN["Ventas"]
            CU06(["CU-06<br/>Registrar venta"])
            CU07(["CU-07<br/>Registrar pago"])
            CU08(["CU-08<br/>Consultar ventas"])
        end

        subgraph CAJA["Caja"]
            CU09(["CU-09<br/>Abrir caja"])
            CU10(["CU-10<br/>Cerrar caja"])
        end

        subgraph COMP["Compras y proveedores"]
            CU11(["CU-11<br/>Gestionar proveedores"])
            CU12(["CU-12<br/>Registrar compra"])
        end

        subgraph INV["Inventario"]
            CU13(["CU-13<br/>Consultar inventario"])
            CU14(["CU-14<br/>Registrar merma"])
            CU15(["CU-15<br/>Registrar ajuste de inventario"])
        end

        subgraph CLI["Clientes"]
            CU16(["CU-16<br/>Gestionar clientes"])
        end

        subgraph REP["Reportes"]
            CU17(["CU-17<br/>Consultar reporte de ventas"])
            CU18(["CU-18<br/>Consultar reporte de inventario"])
        end
    end

    %% ADMINISTRADOR
    ADM --- CU01
    ADM --- CU02
    ADM --- CU03
    ADM --- CU04
    ADM --- CU05
    ADM --- CU08
    ADM --- CU11
    ADM --- CU13
    ADM --- CU16
    ADM --- CU17
    ADM --- CU18

    %% PERSONAL DE ATENCIÓN / CAJERO
    CAJ --- CU01
    CAJ --- CU06
    CAJ --- CU07
    CAJ --- CU08
    CAJ --- CU09
    CAJ --- CU10
    CAJ --- CU16

    %% ENCARGADO DE COMPRAS
    COM --- CU01
    COM --- CU11
    COM --- CU12

    %% ENCARGADO DE ALMACÉN
    ALM --- CU01
    ALM --- CU13
    ALM --- CU14
    ALM --- CU15

    %% RELACIONES ENTRE CASOS DE USO
    CU06 -. "incluye" .-> CU07
```

## Consideraciones

-   **CU-06 Registrar venta** incluye el registro del pago mediante
    **CU-07 Registrar pago**.
-   El cálculo del total de una venta es una operación automática del
    sistema y no se considera un caso de uso independiente.
-   La actualización del inventario después de registrar una compra es
    automática.
-   El descuento de insumos después de una venta se realiza
    automáticamente de acuerdo con la receta del producto.
-   La gestión de clientes es básica y permite asociar opcionalmente un
    cliente a una venta.
-   No todas las ventas requieren que el cliente esté registrado.
-   Una misma persona puede desempeñar más de uno de los roles
    definidos.
