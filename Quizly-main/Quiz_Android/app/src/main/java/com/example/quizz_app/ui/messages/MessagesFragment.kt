package com.example.quizz_app.ui.messages

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.quizz_app.R
import com.example.quizz_app.remote.MarkNotificationsReadRequest
import com.example.quizz_app.remote.RetrofitClient
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MessagesFragment : Fragment(R.layout.fragment_messages) {

    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var recycler: RecyclerView
    private lateinit var empty: TextView
    private lateinit var progress: CircularProgressIndicator
    private lateinit var subtitle: TextView
    private lateinit var title: TextView
    private val adapter = MessagesAdapter { item ->
        if (item.readAt.isNullOrBlank()) {
            markRead(listOf(item.id))
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        swipe = view.findViewById(R.id.swipeRefresh)
        recycler = view.findViewById(R.id.recyclerMessages)
        empty = view.findViewById(R.id.tvMessagesEmpty)
        progress = view.findViewById(R.id.progressMessages)
        subtitle = view.findViewById(R.id.tvMessagesSubtitle)
        title = view.findViewById(R.id.tvMessagesTitle)
        when (findNavController().currentDestination?.id) {
            R.id.notificationsFragment -> title.setText(R.string.notifications_title)
            else -> title.setText(R.string.messages_title)
        }

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        swipe.setOnRefreshListener { loadMessages(initial = false) }
        loadMessages(initial = true)
    }

    private fun loadMessages(initial: Boolean) {
        if (FirebaseAuth.getInstance().currentUser == null) {
            adapter.submitList(emptyList())
            empty.visibility = View.VISIBLE
            subtitle.text = ""
            progress.visibility = View.GONE
            swipe.isRefreshing = false
            return
        }
        if (initial) progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val res = withContext(Dispatchers.IO) {
                    RetrofitClient.create(requireContext()).getNotifications(50)
                }
                adapter.submitList(res.items)
                empty.text = getString(R.string.messages_empty)
                empty.visibility = if (res.items.isEmpty()) View.VISIBLE else View.GONE
                subtitle.text = getString(R.string.messages_subtitle_unread, res.unreadCount.toInt())
            } catch (_: Exception) {
                empty.visibility = View.VISIBLE
                empty.text = getString(R.string.messages_error)
            } finally {
                progress.visibility = View.GONE
                swipe.isRefreshing = false
            }
        }
    }

    private fun markRead(ids: List<Long>) {
        if (ids.isEmpty()) return
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    RetrofitClient.create(requireContext()).markNotificationsRead(MarkNotificationsReadRequest(ids))
                }
                loadMessages(initial = false)
            } catch (_: Exception) {
            }
        }
    }
}
