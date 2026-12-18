import { z } from "zod";

export const segmentoSchema = z.object({
  nome: z
    .string()
    .min(1, "Nome é obrigatório")
    .min(2, "Nome deve ter pelo menos 2 caracteres")
    .max(100, "Nome muito longo"),
});

export type SegmentoFormData = z.infer<typeof segmentoSchema>;

export const segmentoDefaultValues: SegmentoFormData = {
  nome: "",
};
