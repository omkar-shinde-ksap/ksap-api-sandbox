"use client";

import { useCallback, useEffect, useState } from "react";
import { useParams } from "next/navigation";
import { Button } from "primereact/button";
import { confirmDialog } from "primereact/confirmdialog";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputSwitch } from "primereact/inputswitch";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { receiverApi } from "@/entities/receiver/api";
import { Receiver } from "@/entities/receiver/types";
import { ruleApi } from "@/entities/rule/api";
import { Rule } from "@/entities/rule/types";
import { templateApi } from "@/entities/template/api";
import { Template } from "@/entities/template/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { useAppToast } from "@/app/providers";

export default function RulesPage() {
  const { profileId } = useParams<{ profileId: string }>();
  const toast = useAppToast();
  const [receivers, setReceivers] = useState<Receiver[]>([]);
  const [templates, setTemplates] = useState<Template[]>([]);
  const [rules, setRules] = useState<Rule[]>([]);
  const [showDialog, setShowDialog] = useState(false);
  const [editingRule, setEditingRule] = useState<Rule | null>(null);
  const [name, setName] = useState("");
  const [receiverId, setReceiverId] = useState("");
  const [templateId, setTemplateId] = useState("");
  const [delaySeconds, setDelaySeconds] = useState(2);
  const [bodyConditions, setBodyConditions] = useState("");
  const [saving, setSaving] = useState(false);

  const load = useCallback(async () => {
    try {
      const [rcvs, tpls] = await Promise.all([
        receiverApi.list(profileId),
        templateApi.list(profileId)
      ]);
      setReceivers(rcvs);
      setTemplates(tpls);
      const lists = await Promise.all(rcvs.map((r) => ruleApi.list(r.id)));
      setRules(lists.flat());
    } catch (err) {
      toast.error(formatApiError(err));
    }
  }, [profileId, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const openCreate = () => {
    setEditingRule(null);
    setName("");
    setReceiverId(receivers[0]?.id || "");
    setTemplateId(templates[0]?.id || "");
    setDelaySeconds(2);
    setBodyConditions("");
    setShowDialog(true);
  };

  const openEdit = (rule: Rule) => {
    setEditingRule(rule);
    setName(rule.name);
    setReceiverId(rule.receiverId);
    setTemplateId(rule.templateId);
    setDelaySeconds(rule.delaySeconds);
    setBodyConditions(rule.bodyConditions || "");
    setShowDialog(true);
  };

  const handleSave = async () => {
    if (!name.trim() || !receiverId || !templateId) {
      toast.error("Name, Receiver, and Template are required");
      return;
    }
    if (bodyConditions.trim()) {
      try {
        JSON.parse(bodyConditions);
      } catch {
        toast.error("Body Conditions must be valid JSON");
        return;
      }
    }
    setSaving(true);
    try {
      if (editingRule) {
        await ruleApi.update(editingRule.id, {
          name: name.trim(),
          receiverId,
          templateId,
          delaySeconds,
          bodyConditions: bodyConditions.trim() || null,
          enabled: editingRule.enabled
        });
        toast.success("Rule updated");
      } else {
        await ruleApi.create({ name: name.trim(), receiverId, templateId, delaySeconds, bodyConditions: bodyConditions.trim() || null });
        toast.success("Rule created (starts disabled)");
      }
      setShowDialog(false);
      load();
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = async (rule: Rule, enabled: boolean) => {
    try {
      const updated = await ruleApi.setEnabled(rule.id, enabled);
      setRules((prev) => prev.map((r) => (r.id === updated.id ? updated : r)));
      toast.info(`Rule "${rule.name}" ${enabled ? "enabled" : "disabled"}`);
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDelete = (rule: Rule) => {
    confirmDialog({
      message: `Delete rule "${rule.name}"?`,
      header: "Confirm Delete",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await ruleApi.remove(rule.id);
          setRules((prev) => prev.filter((r) => r.id !== rule.id));
          toast.success("Rule deleted");
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const rcvMap = new Map(receivers.map((r) => [r.id, r]));
  const tplMap = new Map(templates.map((t) => [t.id, t]));

  return (
    <div>
      <div className="flex flex-wrap justify-content-between align-items-center gap-3 mb-4">
        <div>
          <h1 className="text-xl font-bold text-900 m-0">Auto-Reply Rules</h1>
          <p className="text-sm text-600 mt-1 mb-0">Trigger outbound templates when an inbound receiver is hit.</p>
        </div>
        <Button label="New Rule" icon="pi pi-plus" onClick={openCreate} disabled={!receivers.length || !templates.length} />
      </div>

      <div className="p-3 mb-3 border-round border-1 text-xs" style={{ background: "#eff6ff", borderColor: "#bfdbfe", color: "#1d4ed8" }}>
        New rules start disabled by default. Delay is measured in <strong>seconds</strong>.
      </div>

      <div className="flex flex-column gap-3">
        {rules.length === 0 ? (
          <div className="sandbox-card p-6 text-center text-sm text-500">No rules created yet.</div>
        ) : (
          rules.map((rule) => {
            const rcv = rcvMap.get(rule.receiverId);
            const tpl = tplMap.get(rule.templateId);
            return (
              <div key={rule.id} className="sandbox-card p-4">
                <div className="flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
                  <div className="flex align-items-center gap-3">
                    <span className="font-bold text-900">{rule.name}</span>
                  </div>
                  <div className="flex align-items-center gap-3">
                    <InputSwitch checked={rule.enabled} onChange={(e) => handleToggle(rule, Boolean(e.value))} />
                    <Button icon="pi pi-pencil" text size="small" onClick={() => openEdit(rule)} />
                    <Button icon="pi pi-trash" text severity="danger" size="small" onClick={() => handleDelete(rule)} />
                  </div>
                </div>
                <div className="flex flex-wrap align-items-center gap-2 text-xs">
                  <span className="sandbox-badge badge-gray">
                    Inbound {rcv ? `${rcv.httpMethod} ${rcv.pathPattern}` : rule.receiverId}
                  </span>
                  <i className="pi pi-arrow-right text-400" />
                  <span className="sandbox-badge badge-amber">Wait {rule.delaySeconds} sec</span>
                  <i className="pi pi-arrow-right text-400" />
                  <span className="sandbox-badge badge-blue mono">
                    Send {tpl ? tpl.code : rule.templateId}
                  </span>
                </div>
              </div>
            );
          })
        )}
      </div>

      <Dialog
        header={editingRule ? "Edit Rule" : "New Rule"}
        visible={showDialog}
        onHide={() => setShowDialog(false)}
        style={{ width: "min(520px, 95vw)" }}
        modal
      >
        <div className="flex flex-column gap-3">
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Rule Name *</label>
            <InputText value={name} onChange={(e) => setName(e.target.value)} className="w-full" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Receiver *</label>
            <Dropdown
              value={receiverId}
              options={receivers.map((r) => ({ label: `${r.httpMethod} ${r.pathPattern} (${r.code})`, value: r.id }))}
              onChange={(e) => setReceiverId(e.value)}
              className="w-full"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Template *</label>
            <Dropdown
              value={templateId}
              options={templates.map((t) => ({ label: `${t.code} (${t.httpMethod})`, value: t.id }))}
              onChange={(e) => setTemplateId(e.value)}
              className="w-full"
            />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Delay (seconds)</label>
            <InputNumber value={delaySeconds} min={0} onValueChange={(e) => setDelaySeconds(e.value || 0)} className="w-full" />
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Body Conditions (JSON, optional)</label>
            <InputTextarea
              value={bodyConditions}
              onChange={(e) => setBodyConditions(e.target.value)}
              rows={3}
              placeholder='{"$.FacilityCode":"DEMO-SITE-01"}'
              className="w-full mono text-xs"
            />
          </div>
          <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
            <Button label="Cancel" outlined onClick={() => setShowDialog(false)} />
            <Button label="Save Rule" icon="pi pi-check" loading={saving} onClick={handleSave} />
          </div>
        </div>
      </Dialog>
    </div>
  );
}
