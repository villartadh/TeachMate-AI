// Test-only resolver: desktop TS source uses extensionless local imports.
export async function resolve(specifier, context, nextResolve) {
  try { return await nextResolve(specifier, context); }
  catch (e) {
    if (e.code !== "ERR_MODULE_NOT_FOUND" || !specifier.startsWith(".") || /\.[a-z]+$/i.test(specifier)) throw e;
    return nextResolve(specifier + ".ts", context);
  }
}
