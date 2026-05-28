import * as admin from "firebase-admin";
import {onObjectFinalized} from "firebase-functions/v2/storage";
import {PDFDocument} from "pdf-lib";

admin.initializeApp();

export const extractFields = onObjectFinalized(
  {region: "europe-central2"},
  async (event) => {
  const object = event.data;
  const filePath = object.name;
  if (!filePath || !filePath.endsWith(".pdf")) return;

  const parts = filePath.split("/");
  if (parts.length < 4 || parts[0] !== "pdfs") return;

  const partyId = parts[1];
  const documentId = parts[2];

  try {
    const bucket = admin.storage().bucket(object.bucket);
    const [buffer] = await bucket.file(filePath).download();

    const pdfDoc = await PDFDocument.load(buffer);
    const form = pdfDoc.getForm();
    const fields = form.getFields();

    const extractedFields = fields.map((field) => {
      const name = field.getName();
      let value = "";
      try {
        const fieldType = field.constructor.name;
        if (fieldType === "PDFCheckBox") {
          value = (field as any).isChecked() ? "true" : "false";
        } else if (fieldType === "PDFDropdown") {
          value = (field as any).getSelected()?.[0] ?? "";
        } else if (fieldType === "PDFTextField") {
          value = (field as any).getText() ?? "";
        }
      } catch (e) {
        value = "";
      }
      return {
        id: name,
        pdfFieldName: name,
        label: formatFieldName(name),
        type: getFieldType(field),
        value,
        group: guessGroup(name),
      };
    });

    const groupMap: Record<string, typeof extractedFields> = {};
    for (const field of extractedFields) {
      if (!groupMap[field.group]) groupMap[field.group] = [];
      groupMap[field.group].push(field);
    }

    const groups = Object.entries(groupMap).map(([groupId, groupFields]) => ({
      id: groupId,
      name: formatGroupName(groupId),
      fields: groupFields,
    }));

    await admin.firestore()
      .collection("parties").doc(partyId)
      .collection("documents").doc(documentId)
      .update({groups, fieldsReady: true});
  } catch (error) {
    console.error("Error extracting fields:", error);
    await admin.firestore()
      .collection("parties").doc(partyId)
      .collection("documents").doc(documentId)
      .update({fieldsReady: false, extractionError: String(error)});
  }
});

function formatFieldName(name: string): string {
  let label = name.replace(/^[A-Za-z]+[\s]?[0-9]*_/, "");
  label = label.replace(/-(Alt|SK)$/, "");
  label = label.replace(/[_\-]/g, " ");
  label = label
    .replace(/\bStr\b/g, "Strength")
    .replace(/\bDex\b/g, "Dexterity")
    .replace(/\bCon\b/g, "Constitution")
    .replace(/\bInt\b/g, "Intelligence")
    .replace(/\bWis\b/g, "Wisdom")
    .replace(/\bCha\b/g, "Charisma")
    .replace(/\bMod\b/g, "Modifier")
    .replace(/\bAtk\b/g, "Attack")
    .replace(/\bHP\b/g, "HP")
    .replace(/\bAC\b/g, "AC")
    .replace(/\bDC\b/g, "DC")
    .replace(/\bXP\b/g, "XP")
    .replace(/\bCP\b/g, "CP")
    .replace(/\bSP\b/g, "SP")
    .replace(/\bEP\b/g, "EP")
    .replace(/\bGP\b/g, "GP")
    .replace(/\bPP\b/g, "PP")
    .replace(/\bSK\b/g, "")
    .replace(/\s+/g, " ")
    .trim();
  return label.replace(/\b\w/g, (c) => c.toUpperCase());
}

function formatGroupName(groupId: string): string {
  const names: Record<string, string> = {
    stats: "Ability Scores",
    skills: "Skills",
    combat: "Combat",
    info: "Character Info",
    spells: "Spells",
    equipment: "Equipment",
    features: "Class Features",
    companion: "Companion",
    description: "Description",
    other: "Other",
  };
  return names[groupId] ?? groupId;
}

function getFieldType(field: any): string {
  const type = field.constructor.name;
  if (type === "PDFCheckBox") return "checkbox";
  return "text";
}

function guessGroup(name: string): string {
  const stripped = name.replace(/^[A-Za-z]+_/, "").toLowerCase();
  const full = name.toLowerCase();

  if (name.endsWith("-Alt") || name.endsWith("-SK")) return "other";

  if (
    /^spellsheet.*save\.\d+\.\d+/.test(full) &&
    !/prepared|spell slot|spell name|spell level/i.test(full)
  ) {
    return "other";
  }

  if (/servant|companion/.test(stripped)) return "companion";

  if (/^(character name|race|background|alignment|xp|level|languages|archetype|class)/.test(stripped)) return "info";

  if (/^(str|dex|con|int|wis|cha) (mod|score|save throw)/.test(stripped)) return "stats";
  if (/^save (str|dex|con|int|wis|cha)/.test(stripped)) return "stats";

  if (/^(expertise|proficiency|skill) /.test(stripped) &&
    !/^proficiency$/.test(stripped)) return "skills";
  if (/^passive (perception|insight)/.test(stripped)) return "skills";

  if (/^(ac|shield bonus|initiative|speed|max hp|current hp|temp hp|used hit dice|total hit dice|spell save|success|fail)/.test(stripped)) return "combat";
  if (/^(light armour|medium armour|heavy armour|shields|simple weapons|martial weapons)/.test(stripped)) return "combat";

  if (/^weapon (name|damage|atk bonus)/.test(stripped)) return "combat";

  if (/^(success|fail) \d/.test(stripped)) return "combat";

  if (
    /^(ki|lay on hands|divine sense|rage|bardic inspiration|sorcery points|wild shape|channel divinity|second wind|action surge|resource|value total)/.test(stripped) ||
    / (used|total)$/.test(stripped)
  ) {
    return "features";
  }

  if (
    /^(proficiency|inspiration|tools|monastic|sacred oath|fighting style|racial traits|archetype|divine smite|divine health|aura|cleansing touch|extra attack|channel divinity|wild shape|bardic inspiration|eldritch invocation|infusion|metamagic|pact boon|favored enemy|natural explorer|sneak attack|rage|reckless attack|second wind|action surge)/.test(stripped)
  ) {
    return "features";
  }

  if (/^(head|amulet|cloak|armour|arms|ring|belt|boots|backpack|item name|item effect|cp|sp|ep|gp|pp|back item|back backpack)/.test(stripped)) return "equipment";
  if (/^(attune|magicitem)/.test(full.replace(/^[a-z]+_/, ""))) return "equipment";
  if (/^back (cp|sp|ep|gp|pp|head|amulet|cloak|armour|arms|ring|belt|boots|backpack|item)/.test(stripped)) return "equipment";

  if (/^back (age|height|weight|eyes|skin|hair|scars|distinguishing|personality|ideals|bonds|flaws|background|allies|enemies|additional)/.test(stripped)) return "description";

  if (
    /^(spell atk|spell save|spell dc|spell_atk|spell slot|spell level|spell name|prepared)/.test(stripped)
  ) {
    return "spells";
  }

  if (/^spellsheet/.test(full)) return "spells";
  if (/^spellsheet 1/.test(full)) return "spells";

  return "other";
}
