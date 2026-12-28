"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Button } from "primereact/button";
import { confirmDialog } from "primereact/confirmdialog";
import { Dropdown } from "primereact/dropdown";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { templateApi } from "@/entities/template/api";
import { Template, TemplateExtract } from "@/entities/template/types";
import { SendResultDto } from "@/entities/profile/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { HttpStatusBadge, MethodBadge, prettyJson } from "@/shared/ui/StatusBadges";
import { useAppToast } from "@/app/providers";

const METHODS = ["POST", "GET", "PUT", "PATCH", "DELETE"];

export default function TemplatesPage() {
  const { profileId } = useParams<{ profileId: string }>();
  const toast = useAppToast();
  const [templates, setTemplates] = useState<Template[]>([]);
  const [selected, setSelected] = useState<Template | null>(null);
  const [extracts, setExtracts] = useState<TemplateExtract[]>([]);
  const [sessionVars, setSessionVars] = useState<Record<string, string>>({});
  const [newExVar, setNewExVar] = useState("");
  const [newExPath, setNewExPath] = useState("$.transmissionId");
  const [previewResult, setPreviewResult] = useState<Record<string, unknown> | null>(null);
  const [sendResult, setSendResult] = useState<SendResultDto | null>(null);
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    try {
      const [list, vars] = await Promise.all([
        templateApi.list(profileId),
        templateApi.getSessionVars(profileId)
      ]);
      setTemplates(list);
      setSessionVars(vars);
      setSelected((curr) => (curr ? list.find((t) => t.id === curr.id) || list[0] || null : list[0] || null));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  }, [profileId, toast]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    if (!selected) {
      setExtracts([]);
      return;
    }
    templateApi.listExtracts(selected.id).then(setExtracts).catch(() => setExtracts([]));
  }, [selected?.id]);

  const handleCreate = async () => {
    const code = `TEMPLATE_${templates.length + 1}`;
    try {
      const created = await templateApi.create({
        profileId,
        code,
        name: "New Outbound Template",
        httpMethod: "POST",
        pathTemplate: "/api/v1/inbound/messages/MESSAGE_TYPE",
        headers: JSON.stringify({ "Content-Type": "application/json", "Idempotency-Key": "{{uuid}}" }, null, 2),
        bodyTemplate: JSON.stringify({ MessageId: "{{uuid}}", EventTime: "{{now}}" }, null, 2)
      });
      setTemplates((prev) => [...prev, created]);
      setSelected(created);
      toast.success(`Created ${created.code}`);
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleSave = async () => {
    if (!selected) return;
    if (selected.headers?.trim()) {
      try {
        JSON.parse(selected.headers);
      } catch {
        toast.error("Headers must be valid JSON");
        return;
      }
    }
    setSaving(true);
    try {
      const updated = await templateApi.update(selected.id, selected);
      setTemplates((prev) => prev.map((t) => (t.id === updated.id ? updated : t)));
      setSelected(updated);
      toast.success("Template saved");
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = () => {
    if (!selected) return;
    confirmDialog({
      message: `Delete template "${selected.code}"?`,
      header: "Confirm Delete",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await templateApi.remove(selected.id);
          const next = templates.filter((t) => t.id !== selected.id);
          setTemplates(next);
          setSelected(next[0] || null);
          toast.success("Template deleted");
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const handleAddExtract = async () => {
    if (!selected || !newExVar.trim() || !newExPath.trim()) return;
    try {
      const added = await templateApi.addExtract(selected.id, {
        source: "RESPONSE",
        varName: newExVar.trim(),
        jsonPath: newExPath.trim()
      });
      setExtracts((prev) => [...prev, added]);
      setNewExVar("");
      toast.success("Extract rule added");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDeleteExtract = async (extractId: string) => {
    if (!selected) return;
    try {
      await templateApi.deleteExtract(selected.id, extractId);
      setExtracts((prev) => prev.filter((e) => e.id !== extractId));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleRender = async () => {
    if (!selected) return;
    try {
      setPreviewResult(await templateApi.render(selected.id));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleSend = async () => {
    if (!selected) return;
    setSaving(true);
    try {
      const result = await templateApi.send(selected.id);
      setSendResult(result);
      setSessionVars(await templateApi.getSessionVars(profileId));
      toast.success(`Sent (${result.statusCode}) in ${result.durationMs} ms`);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleClearSessionVars = async () => {
    try {
      await templateApi.clearSessionVars(profileId);
      setSessionVars({});
      toast.info("Session variables cleared");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  return (
    <div>
      <div className="flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h1 className="text-xl font-bold text-900 m-0">Senders</h1>
          <p className="text-sm text-600 mt-1 mb-0">Create outbound send templates to call external APIs, extract response variables, and preview payloads.</p>
        </div>
        <Button label="New Send Template" icon="pi pi-plus" onClick={handleCreate} />
      </div>

      <div className="grid">
        <div className="col-12 lg:col-4">
          <div className="sandbox-card overflow-hidden mb-3">
            <div className="p-3 surface-50 border-bottom-1 surface-border text-xs font-semibold text-600 uppercase">
              Send Templates ({templates.length})
            </div>
            {templates.length === 0 ? (
              <div className="p-4 text-sm text-500 text-center">No send templates yet.</div>
            ) : (
              templates.map((t) => (
                <div
                  key={t.id}
                  onClick={() => {
                    setSelected(t);
                    setPreviewResult(null);
                    setSendResult(null);
                  }}
                  className={`sandbox-list-row ${
                    selected?.id === t.id ? "bg-blue-50" : "hover:surface-50"
                  }`}
                >
                  <div className="overflow-hidden">
                    <div className="mono text-xs font-bold text-900">{t.code}</div>
                    <div className="text-xs text-500">{t.name}</div>
                  </div>
                  <MethodBadge method={t.httpMethod} />
                </div>
              ))
            )}
          </div>

          <div className="sandbox-card p-3">
            <div className="flex justify-content-between align-items-center mb-2">
              <span className="text-xs font-semibold text-600 uppercase">Session Vars</span>
              <Button label="Clear" text size="small" onClick={handleClearSessionVars} />
            </div>
            {Object.keys(sessionVars).length === 0 ? (
              <div className="text-xs text-500">No extracted values yet.</div>
            ) : (
              <pre className="sandbox-code-block mono">{JSON.stringify(sessionVars, null, 2)}</pre>
            )}
          </div>
        </div>

        <div className="col-12 lg:col-8">
          <div className="sandbox-card p-4">
            {!selected ? (
              <div className="p-6 text-center text-sm text-500">Select or create a send template.</div>
            ) : (
              <div className="flex flex-column gap-3">
                <div className="grid">
                  <div className="col-12 md:col-5">
                    <label className="block text-xs font-semibold text-700 mb-1">Code</label>
                    <InputText
                      value={selected.code}
                      onChange={(e) => setSelected({ ...selected, code: e.target.value })}
                      className="w-full mono text-sm"
                    />
                  </div>
                  <div className="col-12 md:col-7">
                    <label className="block text-xs font-semibold text-700 mb-1">Name</label>
                    <InputText
                      value={selected.name}
                      onChange={(e) => setSelected({ ...selected, name: e.target.value })}
                      className="w-full"
                    />
                  </div>
                </div>
                <div className="flex gap-3">
                  <Dropdown
                    value={selected.httpMethod}
                    options={METHODS}
                    onChange={(e) => setSelected({ ...selected, httpMethod: e.value })}
                    style={{ width: 120 }}
                  />
                  <InputText
                    value={selected.pathTemplate}
                    onChange={(e) => setSelected({ ...selected, pathTemplate: e.target.value })}
                    className="flex-1 mono text-sm"
                  />
                </div>
                <div className="grid">
                  <div className="col-12 md:col-6">
                    <label className="block text-xs font-semibold text-700 mb-1">Headers (JSON)</label>
                    <InputTextarea
                      value={selected.headers || ""}
                      onChange={(e) => setSelected({ ...selected, headers: e.target.value })}
                      rows={6}
                      className="w-full mono text-xs"
                    />
                  </div>
                  <div className="col-12 md:col-6">
                    <label className="block text-xs font-semibold text-700 mb-1">Body Template</label>
                    <InputTextarea
                      value={selected.bodyTemplate || ""}
                      onChange={(e) => setSelected({ ...selected, bodyTemplate: e.target.value })}
                      rows={6}
                      className="w-full mono text-xs"
                    />
                  </div>
                </div>

                <div className="p-3 surface-50 border-round border-1 surface-border">
                  <div className="text-xs font-semibold text-700 uppercase mb-2">Extract Rules</div>
                  <div className="flex flex-column gap-1 mb-2">
                    {extracts.map((ex) => (
                      <div key={ex.id} className="flex justify-content-between align-items-center bg-white border-1 surface-border border-round px-2 py-1 text-xs">
                        <span className="mono">
                          <strong>{ex.varName}</strong> ← {ex.source} {ex.jsonPath}
                        </span>
                        <Button icon="pi pi-trash" text severity="danger" size="small" onClick={() => handleDeleteExtract(ex.id)} />
                      </div>
                    ))}
                  </div>
                  <div className="flex gap-2 flex-wrap">
                    <InputText value={newExVar} onChange={(e) => setNewExVar(e.target.value)} placeholder="varName" className="flex-1 mono text-xs" />
                    <InputText value={newExPath} onChange={(e) => setNewExPath(e.target.value)} placeholder="$.transmissionId" className="flex-1 mono text-xs" />
                    <Button label="Add" icon="pi pi-plus" size="small" onClick={handleAddExtract} />
                  </div>
                </div>

                <div className="flex flex-wrap justify-content-between gap-2 pt-2 border-top-1 surface-border">
                  <div className="flex gap-3">
                    <Button label="Render Preview" icon="pi pi-eye" outlined onClick={handleRender} />
                    <Button label="Delete" icon="pi pi-trash" outlined severity="danger" onClick={handleDelete} />
                  </div>
                  <div className="flex gap-3">
                    <Button label="Save" icon="pi pi-check" outlined loading={saving} onClick={handleSave} />
                    <Button label="Test Send" icon="pi pi-send" loading={saving} onClick={handleSend} />
                  </div>
                </div>

                {previewResult && (
                  <div>
                    <div className="text-xs font-semibold text-700 mb-1">Rendered Preview</div>
                    <pre className="sandbox-code-block mono">{JSON.stringify(previewResult, null, 2)}</pre>
                  </div>
                )}

                {sendResult && (
                  <div className="p-3 surface-50 border-round border-1 surface-border">
                    <div className="flex align-items-center gap-2 mb-2 text-sm">
                      <HttpStatusBadge status={sendResult.statusCode} />
                      <span className="mono text-xs">{sendResult.method} {sendResult.url}</span>
                      <span className="text-xs text-500">{sendResult.durationMs} ms</span>
                    </div>
                    <pre className="sandbox-code-block mono">{prettyJson(sendResult.responseBody)}</pre>
                  </div>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
