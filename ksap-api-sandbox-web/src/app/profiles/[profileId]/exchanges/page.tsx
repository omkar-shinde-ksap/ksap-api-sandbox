"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Button } from "primereact/button";
import { Column } from "primereact/column";
import { DataTable } from "primereact/datatable";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputSwitch } from "primereact/inputswitch";
import { InputText } from "primereact/inputtext";
import { Sidebar } from "primereact/sidebar";
import { TabPanel, TabView } from "primereact/tabview";
import { exchangeApi } from "@/entities/exchange/api";
import { Exchange, ExchangeGroup } from "@/entities/exchange/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { DirectionBadge, HttpStatusBadge, MethodBadge, prettyJson } from "@/shared/ui/StatusBadges";
import { useAppToast } from "@/app/providers";

const DIRECTIONS = [
  { label: "All Directions", value: "" },
  { label: "RECEIVED", value: "RECEIVED" },
  { label: "REPLAYED", value: "REPLAYED" },
  { label: "SENT", value: "SENT" }
];

export default function ExchangesPage() {
  const { profileId } = useParams<{ profileId: string }>();
  const toast = useAppToast();
  const [exchanges, setExchanges] = useState<Exchange[]>([]);
  const [groups, setGroups] = useState<ExchangeGroup[]>([]);
  const [groupMode, setGroupMode] = useState(false);
  const [direction, setDirection] = useState("");
  const [q, setQ] = useState("");
  const [minStatus, setMinStatus] = useState<number | null>(null);
  const [maxStatus, setMaxStatus] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);
  const [selected, setSelected] = useState<Exchange | null>(null);
  const [showSaveTpl, setShowSaveTpl] = useState(false);
  const [tplCode, setTplCode] = useState("");
  const [tplName, setTplName] = useState("");

  const load = useCallback(async () => {
    setLoading(true);
    try {
      if (groupMode) {
        setGroups(await exchangeApi.groups(profileId));
      } else {
        setExchanges(
          await exchangeApi.search({
            profileId,
            direction: direction || undefined,
            q: q.trim() || undefined,
            minStatus: minStatus ?? undefined,
            maxStatus: maxStatus ?? undefined
          })
        );
      }
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setLoading(false);
    }
  }, [profileId, groupMode, direction, q, minStatus, maxStatus, toast]);

  useEffect(() => {
    const t = setTimeout(load, 250);
    return () => clearTimeout(t);
  }, [load]);

  const handleResend = async () => {
    if (!selected) return;
    try {
      const res = await exchangeApi.resend(selected.id);
      toast.success(`Resent (${res.statusCode}) in ${res.durationMs} ms`);
      load();
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleSaveAsTemplate = async () => {
    if (!selected || !tplCode.trim() || !tplName.trim()) return;
    try {
      await exchangeApi.saveAsTemplate(selected.id, tplCode.trim(), tplName.trim());
      toast.success(`Saved template "${tplCode.trim()}"`);
      setShowSaveTpl(false);
      setTplCode("");
      setTplName("");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  return (
    <div>
      <div className="flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h1 className="text-xl font-bold text-900 m-0">Exchanges</h1>
          <p className="text-sm text-600 mt-1 mb-0">Inspect inbound, replayed, and outbound traffic in real time.</p>
        </div>
        <div className="flex align-items-center gap-3">
          <span className="text-xs font-medium text-700">Group by Repeat Key</span>
          <InputSwitch checked={groupMode} onChange={(e) => setGroupMode(Boolean(e.value))} />
          <Button icon="pi pi-refresh" outlined size="small" onClick={load} />
        </div>
      </div>

      {!groupMode && (
        <div className="flex flex-wrap gap-2 mb-3">
          <InputText value={q} onChange={(e) => setQ(e.target.value)} placeholder="Search url or payload..." className="flex-1" style={{ minWidth: 200 }} />
          <Dropdown value={direction} options={DIRECTIONS} onChange={(e) => setDirection(e.value)} style={{ width: 170 }} />
          <InputNumber value={minStatus} onValueChange={(e) => setMinStatus(e.value ?? null)} placeholder="Min status" style={{ width: 120 }} />
          <InputNumber value={maxStatus} onValueChange={(e) => setMaxStatus(e.value ?? null)} placeholder="Max status" style={{ width: 120 }} />
        </div>
      )}

      <div className="sandbox-card sandbox-table-wrap">
        {groupMode ? (
          <pre className="sandbox-code-block mono" style={{ maxHeight: 520, borderRadius: 0 }}>
            {JSON.stringify(groups, null, 2)}
          </pre>
        ) : (
          <DataTable
            value={exchanges}
            loading={loading}
            paginator
            rows={20}
            emptyMessage="No exchanges found."
            stripedRows
          >
            <Column header="Direction" body={(ex: Exchange) => <DirectionBadge direction={ex.direction} />} style={{ width: 115 }} />
            <Column header="Method" body={(ex: Exchange) => <MethodBadge method={ex.method} />} style={{ width: 90 }} />
            <Column field="url" header="URL" className="mono text-xs" />
            <Column field="repeatKey" header="Repeat Key" className="mono text-xs" />
            <Column header="Status" body={(ex: Exchange) => <HttpStatusBadge status={ex.statusCode} />} style={{ width: 90 }} />
            <Column header="Duration" body={(ex: Exchange) => `${ex.durationMs} ms`} style={{ width: 100 }} />
            <Column field="occurredAt" header="Occurred At" className="text-xs" />
            <Column
              header="Actions"
              body={(ex: Exchange) => (
                <Button label="View" icon="pi pi-eye" outlined size="small" onClick={() => setSelected(ex)} />
              )}
              style={{ width: 105 }}
            />
          </DataTable>
        )}
      </div>

      <Sidebar
        visible={Boolean(selected)}
        position="right"
        onHide={() => setSelected(null)}
        style={{ width: "min(560px, 95vw)" }}
        header="Exchange Detail"
      >
        {selected && (
          <div className="flex flex-column gap-3">
            <div className="flex align-items-center gap-2 flex-wrap">
              <DirectionBadge direction={selected.direction} />
              <MethodBadge method={selected.method} />
              <HttpStatusBadge status={selected.statusCode} />
              <span className="text-xs text-500">{selected.durationMs} ms</span>
            </div>
            <div className="mono text-xs surface-50 p-2 border-round border-1 surface-border">{selected.url}</div>
            <div className="text-xs text-600">
              Repeat Key: <strong className="mono">{selected.repeatKey || "—"}</strong> (#{selected.repeatNumber})
            </div>

            <TabView>
              <TabPanel header="Request">
                <div className="text-xs font-semibold text-600 mb-1">Headers</div>
                <pre className="sandbox-code-block mono mb-2">{prettyJson(selected.requestHeaders)}</pre>
                <div className="text-xs font-semibold text-600 mb-1">Body</div>
                <pre className="sandbox-code-block mono">{prettyJson(selected.requestBody)}</pre>
              </TabPanel>
              <TabPanel header="Response">
                <div className="text-xs font-semibold text-600 mb-1">Headers</div>
                <pre className="sandbox-code-block mono mb-2">{prettyJson(selected.responseHeaders)}</pre>
                <div className="text-xs font-semibold text-600 mb-1">Body</div>
                <pre className="sandbox-code-block mono">{prettyJson(selected.responseBody)}</pre>
              </TabPanel>
            </TabView>

            <div className="flex gap-2 pt-2 border-top-1 surface-border">
              <Button label="Resend" icon="pi pi-send" onClick={handleResend} className="flex-1" />
              <Button
                label="Save as Template"
                icon="pi pi-save"
                outlined
                className="flex-1"
                onClick={() => {
                  setTplCode("");
                  setTplName("");
                  setShowSaveTpl(true);
                }}
              />
            </div>
          </div>
        )}
      </Sidebar>

      <Dialog header="Save as Template" visible={showSaveTpl} onHide={() => setShowSaveTpl(false)} style={{ width: "min(440px, 95vw)" }} modal>
        <div className="flex flex-column gap-3">
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Template Code *</label>
            <InputText value={tplCode} onChange={(e) => setTplCode(e.target.value)} className="w-full mono text-sm" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Template Name *</label>
            <InputText value={tplName} onChange={(e) => setTplName(e.target.value)} className="w-full" />
          </div>
          <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
            <Button label="Cancel" outlined onClick={() => setShowSaveTpl(false)} />
            <Button label="Save Template" icon="pi pi-check" onClick={handleSaveAsTemplate} />
          </div>
        </div>
      </Dialog>
    </div>
  );
}
