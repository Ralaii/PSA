import api from "./api";

const BASE = "/api/admin/backup";

const saveBlob = (res, fallback) => {
  const name = /filename="?([^";]+)"?/.exec(res.headers["content-disposition"] ?? "")?.[1] ?? fallback;
  const url = URL.createObjectURL(res.data);
  const a = document.createElement("a");
  a.href = url;
  a.download = name;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
};

// ADMIN only: Settings > Backup (restore: Super Admin only)
export const backupService = {
  info: () => api.get(BASE).then((r) => r.data),

  // Building the ZIP reads every stored file, so allow far longer than the default 5 s.
  // files=false: spreadsheets and data.sql only, much quicker (e.g. right before a restore).
  download: async ({ files = true } = {}) => {
    const res = await api.post(`${BASE}/download`, null, {
      params: { files },
      responseType: "blob",
      timeout: 10 * 60_000,
    });
    const day = new Date().toISOString().slice(0, 10);
    saveBlob(res, files ? `psa-backup-${day}.zip` : `psa-backup-${day}-data-only.zip`);
  },

  // The ZIP goes as the raw body, so it isn't held to the normal 5 MB upload limit.
  restore: (file, onProgress) =>
    api
      .post(`${BASE}/restore`, file, {
        params: { confirm: "RESTORE" },
        headers: { "Content-Type": "application/zip" },
        timeout: 30 * 60_000,
        onUploadProgress: (e) => e.total && onProgress?.(Math.round((e.loaded / e.total) * 100)),
      })
      .then((r) => r.data),
};
