package com.domina.erp.demo;

import com.domina.erp.catalogo.entity.TipoProducto;
import com.domina.erp.seguridad.Roles;
import com.domina.erp.terceros.entity.TipoCliente;
import com.domina.erp.terceros.entity.TipoDocumento;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo fijo de la cafetería de demostración (precios en S/, IGV incluido). Solo datos:
 * los escenarios los crean a través de los Services. Las claves (p. ej. {@code "LECHE"})
 * enlazan insumos, recetas y proveedores sin depender de ids.
 */
final class DatosCafeteria {

    private DatosCafeteria() {
    }

    // ------------------------------------------------------------------ usuarios

    /** Usuario = nombre en minúsculas; contraseña = usuario + "123". */
    record UsuarioDemo(String username, String nombres, String apellidos, String rol) {
        String password() {
            return username + "123";
        }
    }

    static final List<UsuarioDemo> USUARIOS = List.of(
            new UsuarioDemo("josue", "Josue", "Cusquisiban Alcantara", Roles.CAJERO),
            new UsuarioDemo("luis", "Luis", "Ibanez Araujo", Roles.COMPRAS),
            new UsuarioDemo("alison", "Alison", "Cipriano Gomez", Roles.ADMINISTRADOR),
            new UsuarioDemo("camila", "Camila", "Rojas Paredes", Roles.ALMACEN));

    static final String CAJERO = "josue";
    static final String COMPRAS = "luis";
    /** Administradora de prueba: atiende la caja "Barra" (así los reportes muestran dos cajeros). */
    static final String ADMIN_DEMO = "alison";
    static final String ALMACEN = "camila";

    // ------------------------------------------------------------------ cajas y categorías

    static final String CAJA_PRINCIPAL = "Caja principal";
    static final String CAJA_BARRA = "Barra";

    record CategoriaDemo(String nombre, String descripcion) {
    }

    static final List<CategoriaDemo> CATEGORIAS = List.of(
            new CategoriaDemo("Bebidas calientes", "Espresso y bebidas con leche"),
            new CategoriaDemo("Bebidas frías", "Cold brew, frappés y limonadas"),
            new CategoriaDemo("Bebidas embotelladas", "Agua y bebidas listas para llevar"),
            new CategoriaDemo("Postres", "Porciones de tortas, queques y dulces"),
            new CategoriaDemo("Panadería", "Croissants y panes del día"),
            new CategoriaDemo("Sándwiches", "Sándwiches en pan ciabatta"),
            new CategoriaDemo("Café en grano y métodos", "Café para llevar y filtrados de especialidad"));

    // ------------------------------------------------------------------ proveedores

    /**
     * {@code rucBase}: 10 primeros dígitos del RUC; el dígito verificador lo calcula {@link Ruc}.
     * {@code cadaDias}: cada cuántos días visita el proveedor; {@code boleta}: emite boleta.
     */
    record ProveedorDemo(String clave, String rucBase, String razonSocial, String telefono, String correo,
                         int cadaDias, boolean boleta) {
        String ruc() {
            return Ruc.completar(rucBase);
        }
    }

    static final List<ProveedorDemo> PROVEEDORES = List.of(
            new ProveedorDemo("CAFE", "2060148732", "Cafetalera Selva Central S.A.C.", "064213456",
                    "ventas@selvacentral.pe", 7, false),
            new ProveedorDemo("LACTEOS", "2048596321", "Lácteos del Mantaro S.A.C.", "064248110",
                    "pedidos@lacteosmantaro.pe", 2, false),
            new ProveedorDemo("DISTRIB", "2055873419", "Distribuidora Andina de Insumos E.I.R.L.", "014725836",
                    "ventas@andinainsumos.pe", 7, false),
            new ProveedorDemo("ENVASES", "2051247836", "Envases y Descartables Lima S.A.C.", "013698521",
                    "atencion@descartableslima.pe", 6, false),
            new ProveedorDemo("PAN", "2060785214", "Panificadora San Isidro S.A.C.", "014417788",
                    "pedidos@pansanisidro.pe", 2, false),
            new ProveedorDemo("FRESCOS", "2047962583", "Frescos del Valle S.A.C.", "987654321",
                    "frescosdelvalle@gmail.com", 3, true));

    // ------------------------------------------------------------------ insumos

    /**
     * {@code unidadBase}/{@code unidadCompra}: nombres de las unidades de la V1 (gramo, kilogramo,
     * mililitro, litro, unidad). {@code costo}: S/ por unidad de compra. {@code objetivo}: stock
     * ideal en unidad base tras reponer (el cargador lo ajusta al consumo real).
     */
    record InsumoDemo(String clave, String nombre, String unidadBase, String unidadCompra, BigDecimal factorCompra,
                      BigDecimal minimo, BigDecimal costo, BigDecimal objetivo, String proveedor) {
    }

    private static InsumoDemo masa(String clave, String nombre, int minimo, String costoKg, int objetivo, String prov) {
        return new InsumoDemo(clave, nombre, "gramo", "kilogramo", bd("1000"), bd(minimo), bd(costoKg), bd(objetivo), prov);
    }

    private static InsumoDemo volumen(String clave, String nombre, int minimo, String costoL, int objetivo, String prov) {
        return new InsumoDemo(clave, nombre, "mililitro", "litro", bd("1000"), bd(minimo), bd(costoL), bd(objetivo), prov);
    }

    private static InsumoDemo unidad(String clave, String nombre, int minimo, String costo, int objetivo, String prov) {
        return new InsumoDemo(clave, nombre, "unidad", "unidad", BigDecimal.ONE, bd(minimo), bd(costo), bd(objetivo), prov);
    }

    static final List<InsumoDemo> INSUMOS = List.of(
            masa("CAFE_CH", "Café en grano Chanchamayo", 3000, "68.00", 9000, "CAFE"),
            masa("CAFE_VR", "Café en grano Villa Rica", 1500, "75.00", 4000, "CAFE"),
            unidad("BOLSA_250", "Café en grano bolsa 250 g", 6, "22.00", 20, "CAFE"),
            volumen("LECHE", "Leche entera", 8000, "4.80", 24000, "LACTEOS"),
            volumen("CREMA", "Crema de leche", 1000, "18.00", 3000, "LACTEOS"),
            masa("MANTEQ", "Mantequilla", 1000, "36.00", 3000, "LACTEOS"),
            masa("QUESO", "Queso edam", 800, "42.00", 2500, "LACTEOS"),
            volumen("LECHE_ALM", "Leche de almendras", 2000, "14.50", 6000, "DISTRIB"),
            masa("AZUCAR", "Azúcar rubia", 2000, "4.20", 8000, "DISTRIB"),
            masa("CHOCO", "Chocolate en polvo", 1000, "32.00", 3000, "DISTRIB"),
            volumen("JAR_VAI", "Jarabe de vainilla", 750, "38.00", 2000, "DISTRIB"),
            volumen("JAR_CAR", "Jarabe de caramelo", 750, "38.00", 2000, "DISTRIB"),
            volumen("JAR_AVE", "Jarabe de avellana", 500, "42.00", 1500, "DISTRIB"),
            masa("MATCHA", "Matcha en polvo", 200, "260.00", 1000, "DISTRIB"),
            masa("HARINA", "Harina de trigo", 3000, "3.80", 8000, "DISTRIB"),
            masa("MANJAR", "Manjar blanco", 500, "16.00", 2000, "DISTRIB"),
            unidad("VASO8", "Vaso de papel 8 oz", 200, "0.25", 600, "ENVASES"),
            unidad("VASO12", "Vaso de papel 12 oz", 200, "0.30", 800, "ENVASES"),
            unidad("VASO16", "Vaso de papel 16 oz", 150, "0.35", 600, "ENVASES"),
            unidad("TAPA", "Tapa para vaso caliente", 300, "0.10", 1500, "ENVASES"),
            unidad("VASO_FRIO", "Vaso frío 16 oz con tapa domo", 100, "0.45", 500, "ENVASES"),
            unidad("CROISSANT", "Croissant de mantequilla", 15, "2.20", 50, "PAN"),
            unidad("CIABATTA", "Pan ciabatta", 15, "1.20", 40, "PAN"),
            unidad("ALFAJOR", "Alfajor de manjar", 12, "1.50", 40, "PAN"),
            unidad("HUEVOS", "Huevos", 30, "0.55", 120, "FRESCOS"),
            masa("POLLO", "Pollo deshilachado", 1000, "24.00", 4000, "FRESCOS"),
            masa("JAMON", "Jamón inglés", 600, "38.00", 2500, "FRESCOS"),
            unidad("PALTA", "Palta", 10, "1.20", 40, "FRESCOS"),
            masa("LIMON", "Limón", 1000, "5.00", 4000, "FRESCOS"),
            masa("HIELO", "Hielo", 5000, "1.50", 20000, "FRESCOS"),
            unidad("AGUA", "Agua mineral 625 ml", 24, "1.10", 96, "FRESCOS"));

    /** Insumo que se deja sin stock y los que quedan bajo el mínimo (alertas del Inicio y reportes). */
    static final String SIN_STOCK = "JAR_AVE";
    static final List<String> BAJO_STOCK = List.of("LECHE_ALM", "MATCHA", "ALFAJOR");

    // ------------------------------------------------------------------ productos

    /** PREPARADO: {@code receta} (clave de insumo → cantidad en unidad base). REVENTA: {@code insumoReventa}. */
    record VarianteDemo(String nombre, BigDecimal precio, Map<String, BigDecimal> receta, String insumoReventa) {
    }

    /** {@code peso}: popularidad relativa al armar las ventas. */
    record ProductoDemo(String categoria, String nombre, String descripcion, TipoProducto tipo, int peso,
                        List<VarianteDemo> variantes) {
    }

    private static VarianteDemo v(String nombre, String precio, Object... receta) {
        Map<String, BigDecimal> mapa = new LinkedHashMap<>();
        for (int i = 0; i < receta.length; i += 2) {
            mapa.put((String) receta[i], new BigDecimal(receta[i + 1].toString()));
        }
        return new VarianteDemo(nombre, bd(precio), mapa, null);
    }

    private static VarianteDemo reventa(String nombre, String precio, String insumo) {
        return new VarianteDemo(nombre, bd(precio), Map.of(), insumo);
    }

    private static ProductoDemo preparado(String cat, String nombre, String desc, int peso, VarianteDemo... vs) {
        return new ProductoDemo(cat, nombre, desc, TipoProducto.PREPARADO, peso, List.of(vs));
    }

    private static ProductoDemo deReventa(String cat, String nombre, String desc, int peso, VarianteDemo... vs) {
        return new ProductoDemo(cat, nombre, desc, TipoProducto.REVENTA, peso, List.of(vs));
    }

    private static final String CAL = "Bebidas calientes";
    private static final String FRIA = "Bebidas frías";

    static final List<ProductoDemo> PRODUCTOS = List.of(
            preparado(CAL, "Espresso", "Shot de café Chanchamayo", 6,
                    v("Simple", "6.00", "CAFE_CH", 18, "VASO8", 1),
                    v("Doble", "8.00", "CAFE_CH", 36, "VASO8", 1)),
            preparado(CAL, "Americano", "Espresso con agua caliente", 10,
                    v("Chico", "7.00", "CAFE_CH", 18, "VASO8", 1, "TAPA", 1),
                    v("Mediano", "8.50", "CAFE_CH", 18, "VASO12", 1, "TAPA", 1),
                    v("Grande", "10.00", "CAFE_CH", 36, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Cappuccino", "Espresso con leche texturizada", 14,
                    v("Chico", "9.00", "CAFE_CH", 18, "LECHE", 150, "VASO8", 1, "TAPA", 1),
                    v("Mediano", "11.00", "CAFE_CH", 18, "LECHE", 220, "VASO12", 1, "TAPA", 1),
                    v("Grande", "13.00", "CAFE_CH", 36, "LECHE", 300, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Latte", "Espresso con abundante leche", 12,
                    v("Chico", "9.50", "CAFE_CH", 18, "LECHE", 180, "VASO8", 1, "TAPA", 1),
                    v("Mediano", "11.50", "CAFE_CH", 18, "LECHE", 260, "VASO12", 1, "TAPA", 1),
                    v("Grande", "13.50", "CAFE_CH", 36, "LECHE", 340, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Latte de vainilla", "Latte con jarabe de vainilla", 6,
                    v("Mediano", "13.00", "CAFE_CH", 18, "LECHE", 240, "JAR_VAI", 20, "VASO12", 1, "TAPA", 1),
                    v("Grande", "15.00", "CAFE_CH", 36, "LECHE", 320, "JAR_VAI", 30, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Mocaccino", "Espresso, chocolate y leche", 5,
                    v("Mediano", "13.00", "CAFE_CH", 18, "LECHE", 220, "CHOCO", 20, "VASO12", 1, "TAPA", 1),
                    v("Grande", "15.00", "CAFE_CH", 36, "LECHE", 300, "CHOCO", 30, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Chocolate caliente", "Chocolate con leche entera", 5,
                    v("Mediano", "10.00", "CHOCO", 30, "LECHE", 240, "AZUCAR", 10, "VASO12", 1, "TAPA", 1),
                    v("Grande", "12.00", "CHOCO", 40, "LECHE", 320, "AZUCAR", 15, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Matcha latte", "Té matcha con leche", 3,
                    v("Mediano", "14.00", "MATCHA", 4, "LECHE", 240, "VASO12", 1, "TAPA", 1),
                    v("Grande", "16.00", "MATCHA", 6, "LECHE", 320, "VASO16", 1, "TAPA", 1)),
            preparado(CAL, "Latte con leche de almendras", "Latte sin lactosa", 3,
                    v("Mediano", "14.00", "CAFE_CH", 18, "LECHE_ALM", 240, "VASO12", 1, "TAPA", 1),
                    v("Grande", "16.00", "CAFE_CH", 36, "LECHE_ALM", 320, "VASO16", 1, "TAPA", 1)),
            preparado(FRIA, "Cold brew", "Café Villa Rica infusionado en frío por 18 horas", 6,
                    v("Mediano", "11.00", "CAFE_VR", 30, "HIELO", 120, "VASO_FRIO", 1),
                    v("Grande", "13.00", "CAFE_VR", 40, "HIELO", 160, "VASO_FRIO", 1)),
            preparado(FRIA, "Frappé de caramelo", "Café, leche, hielo y caramelo con crema", 5,
                    v("Grande", "16.00", "CAFE_CH", 18, "LECHE", 200, "HIELO", 200, "JAR_CAR", 30, "CREMA", 30,
                            "VASO_FRIO", 1)),
            preparado(FRIA, "Iced latte de avellana", "Latte frío con jarabe de avellana", 4,
                    v("Grande", "15.00", "CAFE_CH", 18, "LECHE", 220, "HIELO", 150, "JAR_AVE", 30, "VASO_FRIO", 1)),
            preparado(FRIA, "Limonada frozen", "Limonada licuada con hielo", 5,
                    v("Grande", "10.00", "LIMON", 80, "AZUCAR", 30, "HIELO", 250, "VASO_FRIO", 1)),
            deReventa("Bebidas embotelladas", "Agua mineral 625 ml", "Sin gas", 4,
                    reventa("Botella", "3.50", "AGUA")),
            preparado("Postres", "Queque de chocolate", "Porción de queque casero", 5,
                    v("Porción", "8.00", "HARINA", 40, "HUEVOS", "0.5", "CHOCO", 15, "MANTEQ", 15, "AZUCAR", 25)),
            preparado("Postres", "Torta tres leches", "Porción de torta tres leches", 4,
                    v("Porción", "9.50", "HARINA", 35, "HUEVOS", 1, "LECHE", 60, "CREMA", 30, "AZUCAR", 30)),
            preparado("Postres", "Cookie con chispas de chocolate", "Galleta horneada en casa", 3,
                    v("Unidad", "5.00", "HARINA", 30, "MANTEQ", 15, "AZUCAR", 15, "CHOCO", 10, "HUEVOS", "0.25")),
            deReventa("Postres", "Alfajor de manjar", "Alfajor artesanal", 4,
                    reventa("Unidad", "4.50", "ALFAJOR")),
            deReventa("Panadería", "Croissant de mantequilla", "Croissant del día", 6,
                    reventa("Unidad", "6.00", "CROISSANT")),
            preparado("Panadería", "Croissant de jamón y queso", "Croissant relleno y gratinado", 4,
                    v("Unidad", "9.50", "CROISSANT", 1, "JAMON", 30, "QUESO", 25)),
            preparado("Sándwiches", "Sándwich de pollo y palta", "En pan ciabatta", 5,
                    v("Ciabatta", "14.00", "CIABATTA", 1, "POLLO", 90, "PALTA", "0.5")),
            preparado("Sándwiches", "Sándwich de jamón y queso", "En pan ciabatta con mantequilla", 4,
                    v("Ciabatta", "12.00", "CIABATTA", 1, "JAMON", 50, "QUESO", 40, "MANTEQ", 10)),
            deReventa("Café en grano y métodos", "Café en grano 250 g", "Bolsa de café Chanchamayo tostado", 1,
                    reventa("Bolsa", "32.00", "BOLSA_250")),
            preparado("Café en grano y métodos", "Método V60", "Filtrado en V60 con café Villa Rica", 2,
                    v("Taza", "12.00", "CAFE_VR", 20, "VASO12", 1, "TAPA", 1)),
            preparado("Café en grano y métodos", "Método Chemex", "Filtrado en Chemex para dos", 1,
                    v("Para compartir", "22.00", "CAFE_VR", 40, "VASO12", 2, "TAPA", 2)));

    // ------------------------------------------------------------------ clientes

    record ClienteDemo(TipoCliente tipo, TipoDocumento tipoDocumento, String documento, String nombres,
                       String apellidos, String razonSocial, String telefono, String correo) {
    }

    private static ClienteDemo persona(String dni, String nombres, String apellidos, String telefono, String correo) {
        return new ClienteDemo(TipoCliente.PERSONA, TipoDocumento.DNI, dni, nombres, apellidos, null, telefono, correo);
    }

    private static ClienteDemo empresa(String rucBase, String razonSocial, String telefono, String correo) {
        return new ClienteDemo(TipoCliente.EMPRESA, TipoDocumento.RUC, Ruc.completar(rucBase), null, null,
                razonSocial, telefono, correo);
    }

    static final List<ClienteDemo> CLIENTES = List.of(
            persona("45872136", "Rosa", "Huamán Quispe", "987123456", "rosa.huaman@gmail.com"),
            persona("41239876", "Jorge", "Mendoza Paredes", "976543210", null),
            persona("72458913", "Lucía", "Flores Rojas", "965432187", "lucia.flores@hotmail.com"),
            persona("70125634", "Diego", "Salazar Vargas", null, null),
            persona("74896321", "Camila", "Torres Castillo", "954321876", "camila.torres@gmail.com"),
            persona("43567812", "Miguel", "Chávez León", "943218765", null),
            persona("76321458", "Valeria", "Ramírez Soto", "932187654", "valeria.rs@gmail.com"),
            persona("46987123", "Andrés", "Gutiérrez Díaz", null, "agutierrez@outlook.com"),
            persona("73214569", "Sofía", "Castro Medina", "921876543", null),
            persona("48123657", "Renato", "Vílchez Campos", "918765432", null),
            persona("71569842", "Paola", "Aguilar Núñez", "998877665", "paola.aguilar@gmail.com"),
            empresa("2054789632", "Estudio Contable Ríos & Asociados S.A.C.", "014456789", "contacto@riosasociados.pe"),
            empresa("2060321478", "Coworking Miraflores Hub S.A.C.", "016547890", "hola@mirafloreshub.pe"),
            empresa("2060654789", "Agencia Creativa Pixel Andino E.I.R.L.", null, "equipo@pixelandino.pe"),
            empresa("2051478965", "Consultora Inca Datos S.A.C.", "017894561", null),
            empresa("2049632587", "Clínica Dental Sonrisa Feliz S.A.C.", "012345678", "citas@sonrisafeliz.pe"));

    // ------------------------------------------------------------------ mermas y caja

    record MermaDemo(String insumo, int cantidad, String motivo) {
    }

    static final List<MermaDemo> MERMAS = List.of(
            new MermaDemo("LECHE", 1000, "Leche vencida"),
            new MermaDemo("CROISSANT", 2, "Croissants del día anterior"),
            new MermaDemo("VASO12", 6, "Vasos dañados en el almacén"),
            new MermaDemo("PALTA", 2, "Palta en mal estado"),
            new MermaDemo("HUEVOS", 3, "Huevos rotos en la recepción"),
            new MermaDemo("HIELO", 2000, "Hielo derretido por corte de luz"));

    static final List<String> MOTIVOS_EGRESO = List.of(
            "Compra de hielo en bodega", "Pago de movilidad para delivery", "Compra de servilletas",
            "Propina del repartidor", "Compra de limones en el mercado");

    static BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }

    static BigDecimal bd(int valor) {
        return BigDecimal.valueOf(valor);
    }
}
