"use client";
// Preferências (RF3.CA03): tema, idioma, densidade, tamanho da fonte, reduzir movimento, skin da Mesa, arte de fundo,
// notificações, fuso, WIP e modo de IA — aplicadas imediatamente e persistidas (local agora; API no Bloco 3).
// Sessões (RF2.CA05) já fala com a API (Bloco 4, D-62); Conta (perfil + 2FA, D-144), Dados (excluir com 30 dias para reativar,
// D-145) e Termos (Velion, D-143) também. Privacidade segue como esqueleto (LGPD C, RF3.CA07–CA24). Conectores (RF4, RF20.CA07, RF23,
// RF34) liga contas do Google e da Microsoft e mostra o catálogo de fontes — carregado só quando a aba abre (o catálogo é grande).
import dynamic from "next/dynamic";
import { useState } from "react";
import { BackgroundArt, Badge, Button, Card, Checkbox, EmptyState, Field, Input, LoadingState, RadioCards, Select, Switch, WS_BACKGROUNDS, useToast } from "@/components/ui";
import { RfPage } from "@/components/shell/RfPage";
import { SessionsPanel } from "@/components/settings/SessionsPanel";
import { AccountPanel } from "@/components/account/AccountPanel";
import { DataPanel } from "@/components/account/DataPanel";
import { TermsPanel } from "@/components/account/TermsPanel";
import { useDeskSkinLock } from "@/components/store/SkinLock";
import { useI18n } from "@/lib/i18n/useI18n";
import type { Locale } from "@/lib/i18n/state";
import { pageByRoute } from "@/lib/pages/registry";
import { usePreferences } from "@/lib/preferences/PreferencesProvider";
import { AUTONOMY_MODES, type AutonomyMode } from "@/lib/ai/autonomy";
import { AI_MODES, DENSITIES, DESK_SKINS, FONT_SCALES, THEMES, type AiMode, type Density, type DeskSkin, type FontScale, type Theme } from "@/lib/preferences/types";

const PAGE = pageByRoute("/settings")!;
const TIMEZONES = ["America/Sao_Paulo", "America/Manaus", "America/Rio_Branco", "America/Noronha", "America/Belem", "America/Fortaleza", "America/Recife", "America/Bahia", "America/Cuiaba", "America/Campo_Grande", "America/Boa_Vista", "UTC"];
const SKELETON_TABS = new Set(["privacidade"]);
const ConnectorsPanel = dynamic(() => import("@/components/connectors/ConnectorsPanel").then((m) => m.ConnectorsPanel), { loading: () => <LoadingState /> });
// Profissão preferida (RF81, D-147/D-148): o autocompletar usa o catálogo de ramos, que é grande — carregado só com a aba Trabalho
const OccupationSettingsCard = dynamic(() => import("@/components/career/OccupationSettingsCard").then((m) => m.OccupationSettingsCard), { loading: () => <LoadingState /> });
const DENSITY_PREVIEW_GAP: Record<Density, string> = {
  compacta: "gap-0.5",
  normal: "gap-1",
  confortavel: "gap-2",
};
function Appearance() {
  const { t, locales } = useI18n();
  const { prefs, update, reset, resolvedTheme } = usePreferences();
  const skinLock = useDeskSkinLock(); // RF42: skin vendida na Loja fica bloqueada até a compra
  const { toast } = useToast();
  return (
    <div className="grid gap-[var(--ws-space-4)]">
      <Card title={t("settings.theme")} eyebrow={t("settings.appliedNow")}>
        <RadioCards
          label={t("settings.theme")}
          value={prefs.theme}
          onValueChange={(v) => update({ theme: v as Theme })}
          columns={3}
          options={THEMES.map((th) => ({ value: th, label: t(`theme.${th}`), hint: th === "auto" ? t("theme.autoHint", { theme: t(`theme.${resolvedTheme}`) }) : undefined }))}
        />
      </Card>
      <Card title={t("settings.language")}>
        <RadioCards
          label={t("settings.language")}
          value={prefs.language}
          onValueChange={(v) => update({ language: v as Locale })}
          columns={3}
          options={locales.filter((l) => !l.qa).map((l) => ({ value: l.code, label: l.label }))}
        />
        <Checkbox className="mt-3" checked={prefs.language === "qps-ploc"} onCheckedChange={(v) => update({ language: v ? "qps-ploc" : "pt-BR" })} label={t("settings.pseudoLocale")} hint={t("settings.pseudoLocaleHint")} />
      </Card>
      <div className="grid gap-[var(--ws-space-4)] md:grid-cols-2">
        <Card title={t("settings.density")}>
  <RadioCards
    label={t("settings.density")}
    value={prefs.density}
    onValueChange={(value) => update({ density: value as Density })}
    columns={3}
    options={DENSITIES.map((density) => ({
      value: density,
      label: t(`density.${density}`),
      preview: (
        <span
          className={`flex h-full flex-col justify-center px-2 ${DENSITY_PREVIEW_GAP[density]}`}
        >
          <span className="h-1 w-3/4 rounded-full bg-ws-border-strong" />
          <span className="h-1 w-1/2 rounded-full bg-ws-border-strong" />
          <span className="h-1 w-2/3 rounded-full bg-ws-border-strong" />
        </span>
      ),
    }))}
  />
</Card>
        <Card title={t("settings.fontScale")}>
          <RadioCards label={t("settings.fontScale")} value={String(prefs.fontScale)} onValueChange={(v) => update({ fontScale: Number(v) as FontScale })} columns={4} options={FONT_SCALES.map((f) => ({ value: String(f), label: `${f}%` }))} />
        </Card>
      </div>
      <Card title={t("settings.motion")}>
        <Switch checked={prefs.reduceMotion} onCheckedChange={(v) => update({ reduceMotion: v })} label={t("settings.reduceMotion")} hint={t("settings.reduceMotionHint")} />
      </Card>
      <Card title={t("settings.deskSkin")} eyebrow="RF22 · RF38.CA08">
        <RadioCards
          label={t("settings.deskSkin")}
          value={prefs.deskSkin}
          onValueChange={(v) => update({ deskSkin: v as DeskSkin })}
          columns={4}
          options={DESK_SKINS.map((s) => ({ value: s, label: t(`deskSkin.${s}`), preview: <BackgroundArt skin={s} minHeight="2.5rem" className="rounded-none border-0" />, ...skinLock(s, prefs.deskSkin) }))}
        />
      </Card>
      <Card title={t("settings.background")} eyebrow={t("settings.backgroundHint")}>
        <RadioCards
          label={t("settings.background")}
          value={prefs.backgroundId}
          onValueChange={(v) => update({ backgroundId: v })}
          columns={4}
          options={WS_BACKGROUNDS.map((b) => ({ value: b.id, label: t(b.labelKey), hint: b.descriptionKey ? t(b.descriptionKey) : b.placeholder ? t("settings.placeholderArt") : undefined, preview: <BackgroundArt backgroundId={b.id} minHeight="2.5rem" className="rounded-none border-0" /> }))}
        />
        <div className="mt-3"><BackgroundArt backgroundId={prefs.backgroundId} minHeight="6rem"><p className="text-[length:var(--ws-text-body-sm)] font-semibold">{t("settings.backgroundPreview")}</p></BackgroundArt></div>
      </Card>
      <div className="flex flex-wrap gap-2">
        <Button variant="ghost" onClick={() => { reset(); toast({ title: t("settings.resetDone"), tone: "info" }); }}>{t("settings.reset")}</Button>
        <Button variant="primary" onClick={() => toast({ title: t("settings.savedLocally"), description: t("settings.savedLocallyHint"), tone: "sucesso" })}>{t("settings.saveHint")}</Button>
      </div>
    </div>
  );
}

function Notifications() {
  const { t } = useI18n();
  const { prefs, update } = usePreferences();
  const n = prefs.notificationPrefs;
  const set = (patch: Partial<typeof n>) => update({ notificationPrefs: { ...n, ...patch } });
  return (
    <Card title={t("tabs.settings.notificacoes")} eyebrow="RF3.CA03 · RF44.CA10">
      <Field label={t("settings.dailyTaskAt")} hint={t("settings.dailyTaskAtHint")}>
        {({ id, describedBy }) => <Input id={id} aria-describedby={describedBy} type="time" value={n.dailyTaskAt} onChange={(e) => set({ dailyTaskAt: e.target.value })} className="max-w-40" />}
      </Field>
      <div className="mt-2 divide-y divide-ws-border">
        {(["email", "push", "mentions", "decia", "seals", "points", "weeklyDigest"] as const).map((k) => (
          <Switch key={k} checked={n[k]} onCheckedChange={(v) => set({ [k]: v })} label={t(`notifPrefs.${k}`)} />
        ))}
        {/* RF41.CA04: avisos diários de prazo próximo e vencido (servidor, no horário acima e no fuso da pessoa) */}
        <Switch checked={n.deadlines} onCheckedChange={(v) => set({ deadlines: v })} label={t("prazosdiarios.settings.deadlines")} />
      </div>
    </Card>
  );
}

function Work() {
  const { t } = useI18n();
  const { prefs, update } = usePreferences();
  const [wip, setWip] = useState(String(prefs.wipLimit));
  return (
    <div className="grid gap-[var(--ws-space-4)] md:grid-cols-2">
      <OccupationSettingsCard className="md:col-span-2" />
      <Card title={t("settings.timezone")}>
        <Field label={t("settings.timezone")}>
          {({ id }) => <Select id={id} value={prefs.timezone} onChange={(e) => update({ timezone: e.target.value })} options={TIMEZONES.map((tz) => ({ value: tz, label: tz }))} />}
        </Field>
      </Card>
      <Card title={t("settings.wipLimit")} eyebrow="RF44.CA05">
        <Field label={t("settings.wipLimit")} hint={t("settings.wipLimitHint")} error={Number(wip) >= 1 && Number(wip) <= 20 ? undefined : t("settings.wipLimitError")}>
          {({ id, describedBy, invalid }) => (
            <Input id={id} aria-describedby={describedBy} invalid={invalid} type="number" min={1} max={20} value={wip} onChange={(e) => { setWip(e.target.value); const v = Number(e.target.value); if (v >= 1 && v <= 20) update({ wipLimit: v }); }} className="max-w-32" />
          )}
        </Field>
      </Card>
      <Card title={t("settings.aiAutonomy")} eyebrow="RF51" className="md:col-span-2">
        <p className="text-[length:var(--ws-text-body-sm)] text-ws-text-muted">{t("settings.aiAutonomyIntro")}</p>
        <RadioCards label={t("settings.aiAutonomy")} value={prefs.aiAutonomyDefault} onValueChange={(v) => update({ aiAutonomyDefault: v as AutonomyMode })} columns={1} options={AUTONOMY_MODES.map((m) => ({ value: m, label: t(`aiAutonomy.${m}`), hint: t(`aiAutonomy.${m}Hint`) }))} />
        <p className="text-[length:var(--ws-text-caption)] text-ws-text-muted" data-testid="autonomy-shared-note">{t("settings.aiAutonomyShared")}</p>
      </Card>
      <Card title={t("settings.aiMode")} eyebrow="RF43.CA06" className="md:col-span-2">
        <RadioCards label={t("settings.aiMode")} value={prefs.aiModeDefault} onValueChange={(v) => update({ aiModeDefault: v as AiMode })} columns={2} options={AI_MODES.map((m) => ({ value: m, label: t(`aiMode.${m}`), hint: t(`aiMode.${m}Hint`) }))} />
      </Card>
    </div>
  );
}

export default function SettingsPage() {
  const { t } = useI18n();
  return (
    <RfPage
      page={PAGE}
      hideCas={false}
      renderTab={(tab) => {
        if (tab === "aparencia") return <Appearance />;
        if (tab === "notificacoes") return <Notifications />;
        if (tab === "trabalho") return <Work />;
        if (tab === "sessoes") return <SessionsPanel />;
        if (tab === "conta") return <AccountPanel />;
        if (tab === "conectores") return <ConnectorsPanel />;
        if (tab === "dados") return <DataPanel />;
        if (tab === "termos") return <TermsPanel />;
        if (SKELETON_TABS.has(tab)) {
          return (
            <EmptyState
              moji="carregando"
              title={t(`tabs.settings.${tab}`)}
              description={t("settings.backendPending")}
              action={<Badge tone="warning">{t("settings.block3")}</Badge>}
            />
          );
        }
        return undefined;
      }}
    />
  );
}
