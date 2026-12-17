import { useId } from 'react'
import type { BloodGroup } from '../api/types.ts'
import { BLOOD_GROUPS } from '../labels.ts'

/** The eight blood groups as one row of large buttons that act as radio buttons. */
export default function BloodGroupPicker(props: {
  label: string
  value: BloodGroup | ''
  onChange: (value: BloodGroup) => void
  error?: string
  hint?: string
}) {
  // Ends in "-error" so a failed submit can scroll to it, like the other fields.
  const errorId = `${useId()}-error`
  return (
    <fieldset>
      <legend className="text-sm font-semibold">{props.label}</legend>
      <div role="radiogroup" aria-describedby={props.error ? errorId : undefined} className="mt-2 grid grid-cols-4 gap-2 sm:grid-cols-8">
        {BLOOD_GROUPS.map((group) => {
          const checked = props.value === group.value
          return (
            <button
              key={group.value}
              type="button"
              role="radio"
              aria-checked={checked}
              onClick={() => props.onChange(group.value)}
              className={`rounded-xl py-3 text-lg font-extrabold ring-1 transition disabled:opacity-60 ${
                checked
                  ? 'bg-brand text-white shadow-sm shadow-brand/30 ring-brand'
                  : 'bg-white text-ink ring-line hover:bg-brand-50 hover:ring-brand-200'
              }`}
            >
              {group.label}
            </button>
          )
        })}
      </div>
      {props.error ? (
        <p id={errorId} className="mt-1.5 text-sm font-medium text-error">{props.error}</p>
      ) : (
        props.hint && <p className="mt-1.5 text-sm text-muted">{props.hint}</p>
      )}
    </fieldset>
  )
}
