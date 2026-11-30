# SAUTEX — correcciones para evaluación

Aplicar los archivos sobre la rama correspondiente, conservando .git y los cambios posteriores del equipo. No se incluyen node_modules, .git, archivos de base de datos ni compilaciones anteriores.

## Orden de despliegue
1. En Render > Environment agregar SAUTEX_ADMIN_CLAVE, SAUTEX_ALMACEN_CLAVE y SAUTEX_CLIENTE_CLAVE con contraseñas distintas de al menos 8 caracteres. Son obligatorias en Render para los datos iniciales. No subirlas a GitHub. Los correos de prueba existentes no cambian. En local siguen funcionando las claves iniciales antiguas. Un nuevo despliegue gratuito recrea SQLite.
2. Actualizar backend en la rama despliegue; probar /api/productos, login, checkout, cambios de estado y precios históricos.
3. Actualizar frontend, npm install, npx expo start --clear. Probar dos clientes en el mismo teléfono, stock y precio, foto, recuperación (aviso y soporte administrativo), reportes PDF, reactivación y cierre de sesión.
4. npx expo-doctor; eas login; eas build:configure; conservar projectId y owner que Expo agregue; eas build -p android --profile preview. El package propuesto com.utp.sautex se puede cambiar si ya existe otro identificador.

## Alcance y limitaciones
- Carrito local por ID y correo, no sincronizado entre dispositivos. El carrito global anterior se descarta para no atribuirlo a una cuenta equivocada.
- Cuatro imágenes iniciales usan referencias ilustrativas de los recursos ya presentes. Para fotos exactas, ponerlas en assets y actualizar src/utilidades/imagenesProducto.js. No representan necesariamente el producto exacto.
- Detalles históricos nuevos en tabla detalle_pedido; se conservan los campos antiguos para compatibilidad con reportes. Los pedidos antiguos no tenían precio unitario histórico y se muestran como no registrado. Los reportes históricos por categoría siguen usando el catálogo actual.
- Checkout almacena datos de entrega y comprobante solicitado; pagos simulados, no emite comprobantes fiscales. No se implementó recuperación por correo, se reemplazó la simulación insegura por instrucciones de soporte.
- Se retiraron RUC y dirección no verificados del PDF. No se agregó guardado directo en Descargas ni nombre personalizado del archivo.
- Pendientes: pruebas de integración reales, concurrencia de stock, relación formal de categorías, SecureStore, paginación, persistencia de Render, optimización de imágenes y pruebas automatizadas. La base SQLite gratuita pierde cambios al reiniciarse.
- Validación realizada: análisis sintáctico de los 27 archivos JS con Babel. Compilación Maven no pudo ejecutarse porque no se pudo descargar Maven en el entorno. No se probó Android ni se modificó Render o GitHub.
