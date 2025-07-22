package com.example.madcourseworkwellnest.meditation

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.example.madcourseworkwellnest.R
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import android.content.DialogInterface // Import for onCancel

class MeditationLeaveConfirmBottomSheet : BottomSheetDialogFragment() {

    // Define an interface for callbacks to the hosting activity/fragment
    interface LeaveConfirmationListener {
        fun onConfirmLeave()
        fun onCancelLeave()
    }

    // A property to hold the listener, initialized by the hosting context
    private var listener: LeaveConfirmationListener? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set style for rounded corners (optional, but common for bottom sheets)
        setStyle(STYLE_NORMAL, R.style.BottomSheetDialogTheme)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_meditation_leave, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val exitSessionTitle: TextView = view.findViewById(R.id.exit_session_title)
        val continueMeditatingText: TextView = view.findViewById(R.id.continue_meditating_text)
        val quitButton: MaterialButton = view.findViewById(R.id.quit_button)
        val cancelButton: MaterialButton = view.findViewById(R.id.cancel_button)

        // Set text from string resources
        exitSessionTitle.text = getString(R.string.exit_session_title)
        continueMeditatingText.text = getString(R.string.continue_meditating_text)
        quitButton.text = getString(R.string.quit_button)
        cancelButton.text = getString(R.string.cancel_button)

        quitButton.setOnClickListener {
            listener?.onConfirmLeave() // Notify listener to confirm leaving
            dismiss() // Dismiss this bottom sheet
        }

        cancelButton.setOnClickListener {
            listener?.onCancelLeave() // Notify listener to cancel leaving
            dismiss() // Dismiss this bottom sheet
        }
    }

    // Attach the listener from the hosting context
    override fun onAttach(context: android.content.Context) {
        super.onAttach(context)
        if (context is LeaveConfirmationListener) {
            listener = context
        } else {
            throw RuntimeException("$context must implement LeaveConfirmationListener")
        }
    }

    override fun onDetach() {
        super.onDetach()
        listener = null // Clear listener to prevent leaks
    }

    // Handle dismissal by swiping down or tapping outside
    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        listener?.onCancelLeave() // Treat as cancel if dismissed without explicit button press
    }
}