import api from "./api";

const DOCS = "/api/document/user/documents";
const unwrap = (res) => res.data;

export const documentService = {
  list: () => api.get(DOCS).then(unwrap),

  upload: ({ file, type }) => {
    const fd = new FormData();
    fd.append("file", file);
    fd.append("type", type);
    return api
      .post(DOCS, fd, {
        headers: { "Content-Type": "multipart/form-data" },
        timeout: 30_000,
      })
      .then(unwrap);
  },

  remove: (id) => api.delete(`${DOCS}/${id}`),

  open: async (id) => {
    const res = await api.get(`${DOCS}/${id}`, { responseType: "blob", timeout: 30_000 });
    const url = URL.createObjectURL(res.data);
    window.open(url, "_blank");
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  },
};